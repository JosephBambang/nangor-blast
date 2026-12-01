package nangorblast.world;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.MoveEffect;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;
import nangorblast.core.TileReaction;

/**
 * Which tiles a player can get to, taking blocks and ice into account (F00.3 #5, #6). A block
 * that a bomb can break counts as passable, because every bomb that breaks one is available
 * from the start (F02.2.2 #1). On ice the player slides to the first normal tile or stops
 * before an obstacle (F07.3.4 #3); tiles it slides over count as reached.
 */
final class Reachability {

    /** The strongest blast, which breaks every breakable block. {@code onExplosion} never changes a tile. */
    private static final DamageSource PUMPED =
            new DamageSource.Damage(DamageKind.EXPLOSION, 0, 2, true, DamageSource.NO_OWNER);

    private final int width;
    private final int height;
    private final Function<Position, Tile> tileAt;

    Reachability(int width, int height, Function<Position, Tile> tileAt) {
        this.width = width;
        this.height = height;
        this.tileAt = tileAt;
    }

    /** Every tile a player starting on {@code start} can stand on or slide over. */
    Set<Position> from(Position start) {
        Set<Position> reached = new HashSet<>(Set.of(start));
        Set<Position> stops = new HashSet<>(Set.of(start));
        Deque<Position> queue = new ArrayDeque<>(stops);
        while (!queue.isEmpty()) {
            Position from = queue.poll();
            for (Direction d : Direction.values()) {
                for (Position stop : move(from, d, reached)) {
                    if (stops.add(stop)) {
                        queue.add(stop);
                    }
                }
            }
        }
        return reached;
    }

    /** The tiles where a step from {@code from} in direction {@code d} can end; records the tiles passed. */
    private Set<Position> move(Position from, Direction d, Set<Position> reached) {
        Set<Position> stops = new HashSet<>();
        Position at = from;
        Position next = from.translate(d);
        while (isPassable(next)) {
            if (!at.equals(from) && !tileAt.apply(next).isWalkable()) {
                stops.add(at); // the unbroken block stops the slide here
            }
            reached.add(next);
            at = next;
            if (!isSlippery(at)) {
                break;
            }
            next = at.translate(d);
        }
        if (!at.equals(from)) {
            stops.add(at);
        }
        return stops;
    }

    private boolean isPassable(Position p) {
        if (p.x() < 0 || p.y() < 0 || p.x() >= width || p.y() >= height) {
            return false;
        }
        Tile tile = tileAt.apply(p);
        return tile.isWalkable() || tile.onExplosion(PUMPED) == TileReaction.DESTROY;
    }

    private boolean isSlippery(Position p) {
        return tileAt.apply(p).onEnter(new Probe(p)) == MoveEffect.SLIDE;
    }

    /** Stands in for a player when asking a tile about its effect. */
    private static final class Probe extends Entity {

        Probe(Position position) {
            super(position);
        }

        @Override
        public EntityKind kind() {
            return EntityKind.PLAYER;
        }

        @Override
        public SpriteId sprite() {
            return SpriteId.PLAYER;
        }

        @Override
        public void update(double dt, GameWorld world) {
            // Never part of a game.
        }
    }
}
