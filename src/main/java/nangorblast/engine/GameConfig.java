package nangorblast.engine;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import nangorblast.core.InvalidConfigException;
import nangorblast.input.KeyBindings;

/**
 * Settings from {@code config/game.properties}. Every value is required and range-checked;
 * there are no silent defaults, so a typo stops the program with a clear message.
 *
 * @param tickRate    simulation ticks per second
 * @param renderFps   redraws per second
 * @param mapFile     map played by Start Game
 * @param playerCount 1, or 2 for co-op (B04)
 * @param randomSeed  seed for random choices; 0 means a new seed every game
 * @param keyBindings key-to-action mapping
 */
public record GameConfig(int tickRate, int renderFps, Path mapFile, int playerCount, long randomSeed,
                         KeyBindings keyBindings) {

    public static final Path DEFAULT_PATH = Path.of("config", "game.properties");

    public static GameConfig load(Path file) throws InvalidConfigException {
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException e) {
            throw new InvalidConfigException("Cannot read config file " + file.toAbsolutePath() + ": " + e.getMessage(), e);
        }
        return fromProperties(props, file.toAbsolutePath().getParent());
    }

    /**
     * @param baseDir directory the config file is in; a relative {@code map.file} is resolved
     *                against its parent (the project root), so {@code config/white-glacier.map} works
     */
    public static GameConfig fromProperties(Properties props, Path baseDir) throws InvalidConfigException {
        int tickRate = intValue(props, "tick.rate", 10, 120);
        int renderFps = intValue(props, "render.fps", 5, 60);
        int players = intValue(props, "players", 1, KeyBindings.MAX_PLAYERS);
        long seed = longValue(props, "random.seed");
        Path map = Path.of(required(props, "map.file"));
        if (!map.isAbsolute() && baseDir != null && baseDir.getParent() != null) {
            map = baseDir.getParent().resolve(map);
        }
        KeyBindings bindings = KeyBindings.fromProperties(props);
        if (players == 2 && !bindings.hasPlayer(2)) {
            throw new InvalidConfigException("players=2 needs keys.p2.* bindings");
        }
        return new GameConfig(tickRate, renderFps, map.normalize(), players, seed, bindings);
    }

    private static String required(Properties props, String key) throws InvalidConfigException {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new InvalidConfigException("Missing setting " + key);
        }
        return value.trim();
    }

    private static int intValue(Properties props, String key, int min, int max) throws InvalidConfigException {
        String raw = required(props, key);
        try {
            int value = Integer.parseInt(raw);
            if (value < min || value > max) {
                throw new InvalidConfigException(key + "=" + value + " is outside " + min + ".." + max);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new InvalidConfigException(key + "=" + raw + " is not a whole number", e);
        }
    }

    private static long longValue(Properties props, String key) throws InvalidConfigException {
        String raw = required(props, key);
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new InvalidConfigException(key + "=" + raw + " is not a whole number", e);
        }
    }
}
