package nangorblast.core;

/** Creates players (P-01). Implemented by the player stream. */
public interface PlayerFactory {

    /**
     * @param playerId 1, or 2 in co-op
     * @param spawn    the spawn point; the player respawns here (F01.2.4)
     * @return a new player; the object must extend {@link Entity}
     */
    PlayerAgent createPlayer(int playerId, Position spawn);
}
