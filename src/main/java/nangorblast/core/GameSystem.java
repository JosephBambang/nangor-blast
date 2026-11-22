package nangorblast.core;

/**
 * A rule set that hooks into a new game, usually by subscribing to {@link GameWorld#events()}.
 * Example: the world stream's power-up drop listens for {@code BlockDestroyed} (F06.3 #7).
 * {@link #install} is called once per game, after initialization and before the first tick.
 */
@FunctionalInterface
public interface GameSystem {

    void install(GameWorld world);
}
