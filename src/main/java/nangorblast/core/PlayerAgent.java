package nangorblast.core;

/**
 * The player role, as seen by the engine, commands, the HUD, and other streams.
 * Implementations must extend {@link Entity} and return themselves from {@link Entity#asPlayer()}.
 * Attribute names follow spec table F01.1.
 */
public interface PlayerAgent extends PowerUpReceiver {

    /** 1 for the first player, 2 for the second (B04). */
    int playerId();

    Position position();

    Direction direction();

    int lives();

    /** True when no lives remain (F01.2.2 #5). */
    default boolean isOutOfLives() {
        return lives() <= 0;
    }

    boolean isInvulnerable();

    int bombCapacity();

    int activeBombs();

    int blastRange();

    double speed();

    boolean isRemoteUnlocked();

    BombType selectedBomb();

    /** The player wants to move one step in {@code direction} (F01.2.3). */
    void requestMove(Direction direction, GameWorld world);

    /** Places the selected bomb on the player's tile if allowed (F02.3.1). */
    void placeBomb(GameWorld world);

    /** Selects the bomb type for the next placement (F02.3, F02.3.2). */
    void selectBomb(BombType type);

    /** Detonates every active Remote Bomb this player owns (F02.3.3). */
    void detonateRemote(GameWorld world);

    /** This player as an entity; implementations extend {@link Entity}. */
    default Entity asEntity() {
        return (Entity) this;
    }
}
