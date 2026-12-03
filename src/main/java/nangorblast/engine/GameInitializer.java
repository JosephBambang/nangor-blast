package nangorblast.engine;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.Difficulty;
import nangorblast.core.EnemyFactory;
import nangorblast.core.Entity;
import nangorblast.core.GameState;
import nangorblast.core.GameSystem;
import nangorblast.core.InvalidMapException;
import nangorblast.core.MapData;
import nangorblast.core.MapDesigner;
import nangorblast.core.MapLoadException;
import nangorblast.core.PlayerAgent;
import nangorblast.core.PlayerFactory;
import nangorblast.core.Position;

/**
 * Builds a new game from a map file, following F00.2 step by step. Restart (F00.4) simply
 * builds a new game, so every entity, power-up effect, score, and timer returns to its
 * initial value by construction.
 */
public final class GameInitializer {

    private static final Logger LOG = LoggerFactory.getLogger(GameInitializer.class);

    private final GameModules modules;
    private final long seed;
    private final int playerCount;

    /**
     * @param seed        0 for a new random seed every game
     * @param playerCount 1, or 2 for co-op (B04)
     */
    public GameInitializer(GameModules modules, long seed, int playerCount) {
        this.modules = Objects.requireNonNull(modules, "modules");
        if (playerCount < 1 || playerCount > 2) {
            throw new IllegalArgumentException("playerCount must be 1 or 2: " + playerCount);
        }
        this.seed = seed;
        this.playerCount = playerCount;
    }

    public int playerCount() {
        return playerCount;
    }

    /** The draft map of the Map Maker (B03). */
    MapDesigner mapDesigner() {
        return modules.mapDesigner();
    }

    /**
     * @throws MapLoadException    the map file cannot be read
     * @throws InvalidMapException the map breaks F00.3; the game does not start (F00.3 #7)
     */
    public Game newGame(Path mapFile) throws MapLoadException, InvalidMapException {
        return newGame(mapFile, Difficulty.DEFAULT);
    }

    /**
     * A new game in the given mode (BXX).
     *
     * @throws MapLoadException    the map file cannot be read
     * @throws InvalidMapException the map breaks F00.3; the game does not start (F00.3 #7)
     */
    public Game newGame(Path mapFile, Difficulty difficulty) throws MapLoadException, InvalidMapException {
        // F00.2 #1: load the map, then validate it (F00.3).
        MapData map = modules.mapLoader().load(mapFile);
        modules.mapValidator().validate(map);
        LOG.info("Loaded map '{}' from {}", map.name(), mapFile);

        Random random = seed == 0 ? new Random() : new Random(seed);
        // F00.2 #5, #6: no bombs or explosions yet; score 0, timer 300 s.
        Game game = new Game(map, random, Game.initialTimer(), difficulty);
        PlayerFactory players = modules.playerFactory().apply(difficulty);
        EnemyFactory enemies = modules.enemyFactory().apply(difficulty);
        new EventLogger().install(game);

        // F00.2 #2, #3: player and Normal Enemies on their spawn points.
        PlayerAgent first = players.createPlayer(1, map.playerSpawn());
        game.addPlayer(first);
        if (playerCount == 2) {
            // B04: the map has one player spawn; player 2 starts on the nearest free tile.
            Position spawn2 = game.nearestFreeTile(map.playerSpawn(), null)
                    .orElseThrow(() -> new InvalidMapException("No free tile near the spawn for player 2"));
            game.addPlayer(players.createPlayer(2, spawn2));
        }
        List<Position> enemySpawns = map.enemySpawns();
        for (int i = 0; i < enemySpawns.size(); i++) {
            game.spawn(enemies.createNormalEnemy(i, enemySpawns.get(i), map));
        }
        // F00.2 #4: the boss in its area.
        game.spawn(enemies.createBoss(map.bossSpawn(), map));
        for (Entity item : map.items()) {
            game.spawn(item);
        }

        // F00.2 #7: map mechanics and other rule sets start.
        for (GameSystem system : modules.systems()) {
            system.install(game);
        }

        // F00.2 #8.
        game.setGameState(GameState.PLAYING);
        LOG.info("New {} game: {} player(s), {} enemies, timer {} s", difficulty.label(), playerCount, enemySpawns.size(),
                game.timer());
        return game;
    }
}
