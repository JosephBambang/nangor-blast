package nangorblast.engine;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import nangorblast.core.Collectible;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.Grid;
import nangorblast.core.InvalidConfigException;
import nangorblast.core.MapData;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;
import nangorblast.player.DefaultPlayerFactory;
import nangorblast.core.fake.FakeTile;

/** Shared helpers for engine tests. */
final class TestSupport {

    static final Path WHITE_GLACIER = Path.of("config", "white-glacier.map");

    private TestSupport() {
    }

    static GameConfig config() {
        try {
            return GameConfig.load(GameConfig.DEFAULT_PATH);
        } catch (InvalidConfigException e) {
            throw new AssertionError(e);
        }
    }

    /** Builds a map from rows using {@code # D R . I X P E B}; no validation. */
    static MapData map(String... rows) {
        Position player = null;
        Position boss = null;
        Position exit = null;
        List<Position> enemies = new ArrayList<>();
        Tile[][] tiles = new Tile[rows.length][rows[0].length()];
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                Position p = new Position(x, y);
                char c = rows[y].charAt(x);
                tiles[y][x] = switch (c) {
                    case '#' -> FakeTile.WALL;
                    case 'D' -> FakeTile.DESTRUCTIBLE;
                    case 'R' -> FakeTile.REINFORCED;
                    case 'I' -> FakeTile.ICE;
                    case 'X' -> FakeTile.EXIT;
                    default -> FakeTile.FLOOR;
                };
                switch (c) {
                    case 'P' -> player = p;
                    case 'B' -> boss = p;
                    case 'X' -> exit = p;
                    case 'E' -> enemies.add(p);
                    default -> { }
                }
            }
        }
        Grid<Tile> grid = Grid.of(rows[0].length(), rows.length, p -> tiles[p.y()][p.x()]);
        return new MapData("Test", grid, player, enemies, boss == null ? player : boss, exit, List.of());
    }

    /** A game on {@code rows} with one player at P and no enemies; state PLAYING. */
    static Game game(String... rows) {
        MapData map = map(rows);
        Game game = new Game(map, new Random(1), 300);
        game.addPlayer(new DefaultPlayerFactory().createPlayer(1, map.playerSpawn()));
        game.setGameState(nangorblast.core.GameState.PLAYING);
        return game;
    }

    /** An entity that records when it is updated. */
    static class Recorder extends Entity {
        private final EntityKind kind;
        private final List<String> log;
        int updates;

        Recorder(EntityKind kind, Position p, List<String> log) {
            super(p);
            this.kind = kind;
            this.log = log;
        }

        @Override
        public EntityKind kind() {
            return kind;
        }

        @Override
        public SpriteId sprite() {
            return SpriteId.WARNING;
        }

        @Override
        public void update(double dt, GameWorld world) {
            updates++;
            log.add(kind.name());
        }
    }

    /** A power-up that counts pickups and disappears. */
    static final class TestPowerUp extends Entity implements Collectible {
        int collected;

        TestPowerUp(Position p) {
            super(p);
        }

        @Override
        public EntityKind kind() {
            return EntityKind.POWER_UP;
        }

        @Override
        public SpriteId sprite() {
            return SpriteId.POWERUP_HEART;
        }

        @Override
        public void update(double dt, GameWorld world) {
        }

        @Override
        public Optional<Collectible> asCollectible() {
            return Optional.of(this);
        }

        @Override
        public void collect(PlayerAgent player, GameWorld world) {
            collected++;
            player.addLife();
            deactivate();
        }
    }
}
