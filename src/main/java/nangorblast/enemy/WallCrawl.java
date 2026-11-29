package nangorblast.enemy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;

import nangorblast.core.Direction;
import nangorblast.core.GameWorld;
import nangorblast.core.Position;

/**
 * Wall Crawl (F05.3.5): Mantis moves quickly to another tile along the arena wall. It deals no
 * damage while moving, but contact damage is back once it arrives. In phase 2 it swings a
 * {@link ScytheSwipe} at the player right after arriving.
 *
 * <p>The destination (PRD pending #10) is a free tile inside the {@link Arena} that touches a
 * wall or the arena edge and is at least {@link #MIN_DISTANCE} tiles away; the path stays inside
 * the arena and goes around blocks.
 */
public class WallCrawl implements AttackPattern {

    /** Active time (F05.3.5). */
    public static final double DURATION_SECONDS = 1.0;
    public static final int MIN_DISTANCE = 3;

    private final ScytheSwipe followUp;
    private List<Position> path = List.of();

    public WallCrawl(ScytheSwipe followUp) {
        this.followUp = Objects.requireNonNull(followUp, "followUp");
    }

    @Override
    public boolean canUse(BossEnemy boss, GameWorld world) {
        return !destinations(boss, world).isEmpty();
    }

    /** Picks a random destination and fixes the path to it. */
    @Override
    public void aim(BossEnemy boss, GameWorld world) {
        Map<Position, Position> parents = reachable(boss, world);
        List<Position> options = destinations(boss, world, parents);
        if (options.isEmpty()) {
            path = List.of();
            return;
        }
        Position goal = options.get(world.random().nextInt(options.size()));
        LinkedList<Position> steps = new LinkedList<>();
        for (Position p = goal; !p.equals(boss.position()); p = parents.get(p)) {
            steps.addFirst(p);
        }
        path = List.copyOf(steps);
    }

    /** No damage while crawling (F05.3.5). */
    @Override
    public List<Position> targetTiles(BossEnemy boss, GameWorld world) {
        return List.of();
    }

    @Override
    public void execute(BossEnemy boss, GameWorld world) {
        boss.setContactDamage(false);
        boss.moveAlong(path, duration(boss.phase()));
    }

    /** Phase 2: a Scythe Swipe toward the player right after arriving. */
    @Override
    public Optional<AttackPattern> followUp(BossEnemy boss, GameWorld world) {
        return boss.phase() >= 2 && boss.nearestPlayer(world).isPresent() ? Optional.of(followUp) : Optional.empty();
    }

    @Override
    public double duration(int phase) {
        return DURATION_SECONDS;
    }

    @Override
    public boolean makesVulnerable() {
        return false;
    }

    /** The path chosen by the last {@link #aim}, not including the boss's starting tile. */
    public List<Position> path() {
        return path;
    }

    private List<Position> destinations(BossEnemy boss, GameWorld world) {
        return destinations(boss, world, reachable(boss, world));
    }

    private static List<Position> destinations(BossEnemy boss, GameWorld world, Map<Position, Position> reachable) {
        List<Position> result = new ArrayList<>();
        for (Position p : reachable.keySet()) {
            if (p.manhattan(boss.position()) >= MIN_DISTANCE && touchesWall(p, boss.arena(), world)) {
                result.add(p);
            }
        }
        result.sort((a, b) -> a.y() != b.y() ? Integer.compare(a.y(), b.y()) : Integer.compare(a.x(), b.x()));
        return result;
    }

    /** Breadth-first search inside the arena: each reachable tile mapped to the tile it was reached from. */
    private static Map<Position, Position> reachable(BossEnemy boss, GameWorld world) {
        Map<Position, Position> parents = new HashMap<>();
        Queue<Position> queue = new ArrayDeque<>(List.of(boss.position()));
        parents.put(boss.position(), null);
        while (!queue.isEmpty()) {
            Position p = queue.poll();
            for (Direction d : Direction.values()) {
                Position next = p.translate(d);
                if (!parents.containsKey(next) && boss.arena().contains(next) && !world.isBlocked(next, boss)) {
                    parents.put(next, p);
                    queue.add(next);
                }
            }
        }
        parents.remove(boss.position());
        return parents;
    }

    private static boolean touchesWall(Position p, Arena arena, GameWorld world) {
        for (Direction d : Direction.values()) {
            Position n = p.translate(d);
            if (!arena.contains(n) || !world.isWalkable(n)) {
                return true;
            }
        }
        return false;
    }
}
