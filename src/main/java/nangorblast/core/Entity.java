package nangorblast.core;

import java.util.Objects;
import java.util.Optional;

/**
 * Base class of everything on the map that is not a tile: players, enemies, the boss, bombs,
 * explosions, power-ups, and effects. Only the {@code game-loop} thread calls these methods.
 *
 * <p>The {@code as...} methods are role queries: an entity that plays a role overrides the
 * method to return itself. The engine uses them instead of {@code instanceof} checks.
 */
public abstract class Entity {

    protected Position position;
    protected boolean active = true;

    protected Entity(Position position) {
        this.position = Objects.requireNonNull(position, "position");
    }

    public Position position() {
        return position;
    }

    /** False once the entity is gone; the engine removes inactive entities at the end of a tick. */
    public boolean isActive() {
        return active;
    }

    public void deactivate() {
        active = false;
    }

    /** Where the entity faces; entities without a facing keep the default. Read by the views. */
    public Direction direction() {
        return Direction.DOWN;
    }

    /** Tiles per second while it moves, 0 for entities that never move. Read by the views. */
    public double speed() {
        return 0;
    }

    public abstract EntityKind kind();

    public abstract SpriteId sprite();

    /**
     * Advances the entity by {@code dt} seconds of game time. Every duration (fuse, cooldown,
     * invulnerability) must be driven by {@code dt} so that pausing freezes it.
     */
    public abstract void update(double dt, GameWorld world);

    /** Whether this entity stops {@code mover} from entering its tile (F01.2.1 #2). */
    public boolean blocks(Entity mover) {
        return false;
    }

    /** Called when damage reaches this entity's tile, for example an explosion (F03.2 #3). */
    public void onHit(DamageSource source, GameWorld world) {
        // Most entities ignore damage; players, enemies, the boss, and bombs override this.
    }

    public Optional<PlayerAgent> asPlayer() {
        return Optional.empty();
    }

    public Optional<Hostile> asHostile() {
        return Optional.empty();
    }

    public Optional<Collectible> asCollectible() {
        return Optional.empty();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + position;
    }
}
