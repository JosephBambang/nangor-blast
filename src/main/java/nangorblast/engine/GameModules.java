package nangorblast.engine;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import nangorblast.core.Difficulty;
import nangorblast.core.EnemyFactory;
import nangorblast.core.GameSystem;
import nangorblast.core.MapDesigner;
import nangorblast.core.MapLoader;
import nangorblast.core.MapValidator;
import nangorblast.core.PlayerFactory;

/**
 * The stream implementations the engine runs with (Dependency Inversion: the engine knows only
 * the {@code core} interfaces). {@link Wiring} builds the real set; tests pass fakes.
 *
 * @param mapLoader     world stream, W-01
 * @param mapValidator  world stream, W-02
 * @param playerFactory player stream, P-01; one factory per mode (BXX)
 * @param enemyFactory  enemy stream, E-01 and E-03; one factory per mode (BXX)
 * @param systems       rule sets installed into every new game, for example power-up drops (W-05)
 * @param mapDesigner   editor stream, B-03
 */
public record GameModules(MapLoader mapLoader, MapValidator mapValidator,
                          Function<Difficulty, PlayerFactory> playerFactory,
                          Function<Difficulty, EnemyFactory> enemyFactory, List<GameSystem> systems,
                          MapDesigner mapDesigner) {

    public GameModules {
        Objects.requireNonNull(mapLoader, "mapLoader");
        Objects.requireNonNull(mapValidator, "mapValidator");
        Objects.requireNonNull(playerFactory, "playerFactory");
        Objects.requireNonNull(enemyFactory, "enemyFactory");
        systems = List.copyOf(systems);
        Objects.requireNonNull(mapDesigner, "mapDesigner");
    }
}
