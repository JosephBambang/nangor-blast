package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.GameSystem;
import nangorblast.core.InvalidMapException;
import nangorblast.core.MapLoadException;
import nangorblast.core.Position;
import nangorblast.core.Rules;

class GameInitializerTest {

    @Test
    void newGameFollowsF002() throws Exception {
        List<String> installed = new ArrayList<>();
        GameModules base = Wiring.defaultModules();
        GameSystem probe = world -> installed.add("installed with " + world.players().size() + " player");
        GameModules modules = new GameModules(base.mapLoader(), base.mapValidator(), base.playerFactory(),
                base.enemyFactory(), List.of(probe), base.mapDesigner());

        Game game = new GameInitializer(modules, 1, 1).newGame(TestSupport.WHITE_GLACIER);

        assertEquals(new Position(1, 1), game.player().position(), "#3 player on its spawn");
        List<Position> enemySpawns = game.currentMap().enemySpawns();
        assertEquals(Rules.NORMAL_ENEMY_COUNT, game.entities(EntityKind.ENEMY).size(), "#3 five enemies");
        for (Entity enemy : game.entities(EntityKind.ENEMY)) {
            assertTrue(enemySpawns.contains(enemy.position()));
        }
        assertEquals(new Position(9, 7), game.entities(EntityKind.BOSS).get(0).position(), "#4 boss");
        assertTrue(game.bombs().isEmpty() && game.explosions().isEmpty(), "#5");
        assertEquals(0, game.score(), "#6 score 0");
        assertEquals(Rules.START_TIMER_SECONDS, game.timer(), "#6 timer 300");
        assertEquals(List.of("installed with 1 player"), installed, "#7 systems started");
        assertEquals(GameState.PLAYING, game.gameState(), "#8");
        assertEquals(new Position(12, 1), game.exitPosition());
    }

    @Test
    void whiteGlacierLayoutMatchesTheSpec() throws Exception {
        Game game = new GameInitializer(Wiring.defaultModules(), 1, 1).newGame(TestSupport.WHITE_GLACIER);
        assertEquals(Rules.MAP_WIDTH, game.width());
        assertEquals(Rules.MAP_HEIGHT, game.height());
        // F07.3.4: Ice Tiles at spec (row, column) 2,5 3,5 4,5 4,10 6,5 8,5 9,10 (1-based).
        int[][] ice = {{2, 5}, {3, 5}, {4, 5}, {4, 10}, {6, 5}, {8, 5}, {9, 10}};
        for (int[] rc : ice) {
            Position p = new Position(rc[1] - 1, rc[0] - 1);
            assertEquals("ICE", game.tileAt(p).sprite().name(), "ice at " + p);
        }
    }

    @Test
    void coopPlacesTheSecondPlayerNextToTheSpawn() throws Exception {
        Game game = new GameInitializer(Wiring.defaultModules(), 1, 2).newGame(TestSupport.WHITE_GLACIER);
        assertEquals(2, game.players().size());
        Position p1 = game.players().get(0).position();
        Position p2 = game.players().get(1).position();
        assertNotEquals(p1, p2);
        assertEquals(1, p1.manhattan(p2));
    }

    @Test
    void restartBuildsAFreshGame() throws Exception {
        GameInitializer init = new GameInitializer(Wiring.defaultModules(), 1, 1);
        Game first = init.newGame(TestSupport.WHITE_GLACIER);
        first.destroyBlock(new Position(8, 1));
        first.tick(10);
        Game second = init.newGame(TestSupport.WHITE_GLACIER);
        assertEquals("DESTRUCTIBLE", second.tileAt(new Position(8, 1)).sprite().name(), "F00.4 #1 map reset");
        assertEquals(Rules.START_TIMER_SECONDS, second.timer(), "F00.4 #2 timer reset");
        assertEquals(Rules.START_LIVES, second.player().lives());
    }

    @Test
    void unknownSymbolIsAMapLoadException(@TempDir Path dir) throws IOException {
        Path file = write(dir, "##############", "#P..Z.......X#");
        assertThrows(MapLoadException.class, () -> new GameInitializer(Wiring.defaultModules(), 1, 1).newGame(file));
    }

    @Test
    void wrongSizeIsAnInvalidMap(@TempDir Path dir) throws IOException {
        Path file = write(dir, "#####", "#PEX#", "#EEE#", "#EB.#", "#####");
        assertThrows(InvalidMapException.class, () -> new GameInitializer(Wiring.defaultModules(), 1, 1).newGame(file));
    }

    @Test
    void missingFileIsAMapLoadException(@TempDir Path dir) {
        assertThrows(MapLoadException.class,
                () -> new GameInitializer(Wiring.defaultModules(), 1, 1).newGame(dir.resolve("none.map")));
    }

    private static Path write(Path dir, String... rows) throws IOException {
        Path file = dir.resolve("test.map");
        Files.write(file, List.of(rows));
        return file;
    }
}
