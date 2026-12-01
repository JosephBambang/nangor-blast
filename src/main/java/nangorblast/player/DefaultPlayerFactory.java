package nangorblast.player;

import nangorblast.bomb.BombFactory;
import nangorblast.core.PlayerAgent;
import nangorblast.core.PlayerFactory;
import nangorblast.core.Position;

/** Creates the players of a game (Factory pattern); player 2 exists only in co-op (B04). */
public class DefaultPlayerFactory implements PlayerFactory {

    private final BombFactory bombs = new BombFactory();

    @Override
    public PlayerAgent createPlayer(int playerId, Position spawn) {
        return new Player(playerId, spawn, bombs);
    }
}
