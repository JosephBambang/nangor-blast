package nangorblast.core;

import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * What a stream may ask of, or do to, the running game. Implemented by the engine; streams
 * receive it in {@link Entity#update} and never see the concrete game class. Only the
 * {@code game-loop} thread calls it, so it needs no locking.
 */
public interface GameWorld {

    int width();

    int height();

    boolean inBounds(Position p);

    /** The tile at {@code p}; {@code p} must be in bounds. */
    Tile tileAt(Position p);

    /** In bounds and the tile is walkable; entities are not considered. */
    boolean isWalkable(Position p);

    /** Not walkable, or an active entity there {@link Entity#blocks blocks} {@code mover}. */
    boolean isBlocked(Position p, Entity mover);

    /** Active entities standing on {@code p}. */
    List<Entity> entitiesAt(Position p);

    /** Active entities of one kind. */
    List<Entity> entities(EntityKind kind);

    /** Every player, including those out of lives. */
    List<PlayerAgent> players();

    /** Adds an entity to the game. It is updated from the next tick on. */
    void spawn(Entity entity);

    /** Replaces the tile at {@code p} with {@link Tile#afterDestroyed()} and publishes {@code BlockDestroyed}. */
    void destroyBlock(Position p);

    /** Calls {@link Entity#onHit} on every active entity at {@code p}. */
    void damageAt(Position p, DamageSource source);

    /**
     * The walkable, unoccupied tile closest to {@code from} (breadth-first), or empty if none.
     * Used for respawn (F01.2.4 #3) and for placing summoned enemies.
     */
    Optional<Position> nearestFreeTile(Position from, Entity mover);

    /** The exit tile position. */
    Position exitPosition();

    /** A new id for one damage activation; see {@link DamageSource#activationId()}. */
    long nextActivationId();

    /** The game's random source; seeded in tests. */
    Random random();

    EventBus events();
}
