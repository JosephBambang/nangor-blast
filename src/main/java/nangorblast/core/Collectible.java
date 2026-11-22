package nangorblast.core;

/** Something a player picks up by entering its tile, such as a power-up (F06.3 #1). */
public interface Collectible {

    /** Applies the effect to {@code player}; the collectible should deactivate itself (F06.3 #2). */
    void collect(PlayerAgent player, GameWorld world);
}
