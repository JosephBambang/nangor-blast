package nangorblast.player;

import java.util.Objects;

import nangorblast.bomb.BombFactory;
import nangorblast.core.Difficulty;
import nangorblast.core.PlayerAgent;
import nangorblast.core.PlayerFactory;
import nangorblast.core.Position;

/** Creates the players of a game (Factory pattern); player 2 exists only in co-op (B04). */
public class DefaultPlayerFactory implements PlayerFactory {

    private final BombFactory bombs = new BombFactory();
    private final Difficulty difficulty;

    /** Players of the spec (Hard). */
    public DefaultPlayerFactory() {
        this(Difficulty.DEFAULT);
    }

    /** Players for a mode of the BXX bonus; in Creative they take no damage. */
    public DefaultPlayerFactory(Difficulty difficulty) {
        this.difficulty = Objects.requireNonNull(difficulty, "difficulty");
    }

    @Override
    public PlayerAgent createPlayer(int playerId, Position spawn) {
        return new Player(playerId, spawn, bombs, difficulty);
    }
}
