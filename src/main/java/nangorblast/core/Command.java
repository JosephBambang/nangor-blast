package nangorblast.core;

/**
 * A player action produced from input (Command pattern). The {@code input} thread creates
 * commands; the {@code game-loop} thread executes them, so commands never race with the model.
 */
public interface Command {

    /** The player the command is for; 1 or 2. */
    int playerId();

    void execute(PlayerAgent player, GameWorld world);
}
