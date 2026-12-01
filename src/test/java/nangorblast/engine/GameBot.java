package nangorblast.engine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import nangorblast.bomb.Bomb;
import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.MoveEffect;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.TileReaction;
import nangorblast.input.Commands;

/**
 * A simple player for the integration test. It uses only the commands a person has. Every tick
 * it looks a few seconds ahead: it knows when each bomb explodes and where enemies could be,
 * picks the safest and then the quickest way towards its goal, and places a bomb only if it can still get away.
 */
final class GameBot {

    private static final DamageSource BLAST = DamageSource.of(DamageKind.EXPLOSION, 0);
    private static final int STEPS = 18;
    private static final double FUSE = 3.0;
    private static final int HIT = 100_000;
    private static final int FAR = 500;

    private record Threat(Set<Position> area, double from, double to) {
    }

    private record Plan(int cost, Direction first) {
    }

    private final Game game;
    private final PlayerAgent me;
    private Entity goalOwner;
    private Position goal;

    GameBot(Game game) {
        this.game = game;
        this.me = game.player();
    }

    /** One decision per tick. */
    void act() {
        if (me.isOutOfLives()) {
            return;
        }
        Optional<Entity> target = target();
        int[] distance = distances(goal(target));
        List<Threat> threats = threats();
        Plan plan = plan(threats, distance, null);
        if (me.activeBombs() < me.bombCapacity() && Bomb.at(me.position(), game).isEmpty() && bombIsUseful(target)) {
            List<Threat> withBomb = new ArrayList<>(threats);
            double fuse = game.bombs().stream().map(Bomb.class::cast)
                    .filter(b -> blast(b.position(), b.blastRange()).contains(me.position()))
                    .mapToDouble(Bomb::fuseTime).min().orElse(FUSE);
            withBomb.add(new Threat(blast(me.position(), me.blastRange()), fuse - 0.2, fuse + 0.6));
            if (fuse > 1.5 && plan(withBomb, distance, me.position()).cost() < HIT) {
                game.execute(new Commands.PlaceBomb(1));
                return;
            }
        }
        if (plan.first() != null) {
            game.execute(new Commands.Move(1, plan.first()));
        }
    }

    /** Where to go: a moving target is followed only from close by, so the bot does not dither between two ways. */
    private Position goal(Optional<Entity> target) {
        if (target.isEmpty()) {
            return game.exitPosition();
        }
        Entity t = target.get();
        if (t != goalOwner || distanceTo(t) <= 3) {
            goalOwner = t;
            goal = t.position();
        }
        return goal;
    }

    /** A vulnerable Mantis nearby, else the nearest Normal Enemy, else Mantis; empty means the exit. */
    private Optional<Entity> target() {
        Optional<Entity> boss = game.entities(EntityKind.BOSS).stream().findFirst();
        Optional<Entity> vulnerable = boss
                .filter(b -> b.asHostile().orElseThrow().isVulnerable() && distanceTo(b) <= 5);
        Optional<Entity> enemy = game.entities(EntityKind.ENEMY).stream()
                .filter(e -> e.asHostile().orElseThrow().requiredForWin() || distanceTo(e) <= 4)
                .min((a, b) -> Integer.compare(distanceTo(a), distanceTo(b)));
        Optional<Entity> keep = Optional.ofNullable(goalOwner)
                .filter(g -> g.isActive() && g.kind() == EntityKind.ENEMY && enemy.map(this::distanceTo).orElse(99) > 4);
        Optional<Entity> close = enemy.filter(e -> distanceTo(e) <= 4);
        Optional<Entity> item = game.powerUps().stream()
                .min((a, b) -> Integer.compare(distanceTo(a), distanceTo(b)));
        return vulnerable.or(() -> close).or(() -> item).or(() -> keep).or(() -> enemy).or(() -> boss);
    }

    private int distanceTo(Entity e) {
        return e.position().manhattan(me.position());
    }

    /** The blast would hit a vulnerable Mantis, an enemy close to it, or a block. */
    private boolean bombIsUseful(Optional<Entity> target) {
        Set<Position> blast = blast(me.position(), me.blastRange());
        for (Entity e : game.enemies()) {
            boolean reached = blast.stream().anyMatch(p -> p.manhattan(e.position()) <= (e.kind() == EntityKind.BOSS ? 0 : 1));
            if (reached && (e.kind() != EntityKind.BOSS || e.asHostile().orElseThrow().isVulnerable())) {
                return true;
            }
        }
        for (Direction d : Direction.values()) {
            Position p = me.position().translate(d);
            if (isBlock(p)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The cheapest way to spend the next {@link #STEPS} steps: every hit costs a lot, and the
     * distance left to the goal after each step costs a little. {@code newBomb} may not be entered.
     */
    private Plan plan(List<Threat> threats, int[] distance, Position newBomb) {
        int cells = game.width() * game.height();
        double step = Math.ceil(30.0 / me.speed()) / 30.0;
        int[][] cost = new int[STEPS + 1][cells];
        Direction[][] first = new Direction[STEPS + 1][cells];
        for (int[] row : cost) {
            Arrays.fill(row, Integer.MAX_VALUE);
        }
        cost[0][index(me.position())] = 0;
        for (int k = 0; k < STEPS; k++) {
            for (int i = 0; i < cells; i++) {
                if (cost[k][i] == Integer.MAX_VALUE) {
                    continue;
                }
                Position from = new Position(i % game.width(), i / game.width());
                Direction begun = first[k][i];
                relax(cost, first, k + 1, from, cost[k][i] + hits(from, (k + 1) * step, threats) + distance[i],
                        begun);
                for (Direction d : Direction.values()) {
                    int time = k;
                    int total = cost[k][i];
                    Position at = from;
                    Position next = from.translate(d);
                    while (time < STEPS && !game.isBlocked(next, me.asEntity()) && !next.equals(newBomb)) {
                        at = next;
                        time++;
                        total += hits(at, time * step, threats) + distance[index(at)];
                        if (game.tileAt(at).onEnter(me.asEntity()) != MoveEffect.SLIDE) {
                            break;
                        }
                        next = at.translate(d);
                    }
                    if (time > k) {
                        relax(cost, first, time, at, total, k == 0 ? d : begun);
                    }
                }
            }
        }
        Plan best = new Plan(Integer.MAX_VALUE, null);
        for (int i = 0; i < cells; i++) {
            if (cost[STEPS][i] != Integer.MAX_VALUE && cost[STEPS][i] + distance[i] < best.cost()) {
                best = new Plan(cost[STEPS][i] + distance[i], first[STEPS][i]);
            }
        }
        return best;
    }

    private void relax(int[][] cost, Direction[][] first, int k, Position p, int value, Direction begun) {
        int i = index(p);
        if (value < cost[k][i]) {
            cost[k][i] = value;
            first[k][i] = begun;
        }
    }

    private int hits(Position p, double time, List<Threat> threats) {
        if (me.isInvulnerable() && time < 0.5) {
            return 0;
        }
        int hits = 0;
        for (Threat t : threats) {
            if (time >= t.from() && time <= t.to() && t.area().contains(p)) {
                hits += HIT;
            }
        }
        return hits;
    }

    private List<Threat> threats() {
        List<Threat> threats = new ArrayList<>();
        for (Entity e : game.bombs()) {
            Bomb bomb = (Bomb) e;
            threats.add(new Threat(blast(bomb.position(), bomb.blastRange()), bomb.fuseTime() - 0.2,
                    bomb.fuseTime() + 0.6));
        }
        for (Entity e : game.entities(EntityKind.EFFECT)) {
            threats.add(new Threat(Set.of(e.position()), 0, e.sprite() == SpriteId.WARNING ? 2.2 : 1.0));
        }
        for (Entity e : game.enemies()) {
            if (e.kind() == EntityKind.BOSS) {
                threats.add(new Threat(Set.of(e.position()), 0, 5));
                continue;
            }
            for (int reach = 0; reach <= 3; reach++) { // an enemy takes a step every 0.5 s
                threats.add(new Threat(around(e.position(), reach), Math.max(0, (reach - 1) * 0.5), 0.5 + reach * 0.5));
            }
        }
        return threats;
    }

    private Set<Position> around(Position center, int radius) {
        Set<Position> area = new HashSet<>(Set.of(center));
        Deque<Position> edge = new ArrayDeque<>(area);
        for (int i = 0; i < radius; i++) {
            Deque<Position> next = new ArrayDeque<>();
            for (Position p : edge) {
                for (Direction d : Direction.values()) {
                    Position n = p.translate(d);
                    if (game.isWalkable(n) && Bomb.at(n, game).isEmpty() && area.add(n)) {
                        next.add(n);
                    }
                }
            }
            edge = next;
        }
        return area;
    }

    /**
     * Steps to the goal from every tile, following the ice. A breakable block counts as a detour
     * of a few steps. Repeats until nothing improves, because a slide is not reversible.
     */
    private int[] distances(Position goal) {
        int[] distance = new int[game.width() * game.height()];
        Arrays.fill(distance, FAR);
        distance[index(goal)] = 0;
        for (boolean changed = true; changed;) {
            changed = false;
            for (int i = 0; i < distance.length; i++) {
                Position from = new Position(i % game.width(), i / game.width());
                if (!isOpen(from)) {
                    continue;
                }
                for (Direction d : Direction.values()) {
                    int value = distanceThrough(from, d, distance);
                    if (value < distance[i]) {
                        distance[i] = value;
                        changed = true;
                    }
                }
            }
        }
        return distance;
    }

    private int distanceThrough(Position from, Direction d, int[] distance) {
        int best = FAR;
        int steps = 0;
        Position at = from;
        for (Position next = from.translate(d); isOpen(next); next = at.translate(d)) {
            if (isBlock(next)) {
                best = Math.min(best, steps + distance[index(at)]); // stops here until the block is gone
                steps += 12;
            }
            at = next;
            steps++;
            if (distance[index(at)] == 0) {
                return Math.min(best, steps);
            }
            if (game.tileAt(at).onEnter(me.asEntity()) != MoveEffect.SLIDE) {
                break;
            }
        }
        return Math.min(best, at.equals(from) ? FAR : steps + distance[index(at)]);
    }

    private boolean isOpen(Position p) {
        return game.isWalkable(p) || isBlock(p);
    }

    private boolean isBlock(Position p) {
        return game.inBounds(p) && game.tileAt(p).onExplosion(BLAST) == TileReaction.DESTROY;
    }

    private Set<Position> blast(
Position center, int range) {
        Set<Position> area = new HashSet<>(Set.of(center));
        for (Direction d : Direction.values()) {
            for (int i = 1; i <= range; i++) {
                Position p = center.translate(d, i);
                if (!game.inBounds(p) || game.tileAt(p).onExplosion(BLAST) != TileReaction.CONTINUE) {
                    break;
                }
                area.add(p);
            }
        }
        return area;
    }

    private int index(Position p) {
        return p.y() * game.width() + p.x();
    }
}
