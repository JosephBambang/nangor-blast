package nangorblast.world;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import nangorblast.core.Grid;
import nangorblast.core.InvalidMapException;
import nangorblast.core.MapData;
import nangorblast.core.MapLoadException;
import nangorblast.core.Position;
import nangorblast.core.Tile;

/** F00.3: every rule has a map that breaks it (W-02). */
class MapRulesValidatorTest {

    /** A valid map; tests replace single rows. */
    private static final String[] VALID = {
        "##############",
        "#P..........X#",
        "#............#",
        "#...D........#",
        "#............#",
        "#.....E......#",
        "#....E.E.....#",
        "#.....E......#",
        "#......E..B..#",
        "##############",
    };

    private final MapRulesValidator validator = new MapRulesValidator();

    @Test
    void whiteGlacierIsValid() throws Exception {
        MapData map = new TextMapLoader().load(Path.of("config", "white-glacier.map"));
        assertDoesNotThrow(() -> validator.validate(map));
    }

    @Test
    void theBaseMapIsValid() throws Exception {
        assertEquals(List.of(), validator.problems(map()));
    }

    @Test
    void rule1Size() throws Exception {
        assertProblem("14x10", new TextMapLoader().parse("Test", List.of("PEEEEEBXD")));
    }

    @Test
    void rule2EnemyCount() throws Exception {
        assertProblem("5 enemy spawns", map(7, "#............#"));
        assertProblem("5 enemy spawns", map(7, "#.....EE.....#"));
    }

    @Test
    void rule2OneExit() throws Exception {
        MapData map = map();
        map.tiles().set(new Position(5, 2), new ExitTile());
        assertProblem("exactly one exit", map);
        MapData none = map();
        none.tiles().set(none.exit(), new FloorTile());
        assertProblem("exactly one exit", none);
    }

    @Test
    void rule4SpawnsStandOnWalkableTiles() throws Exception {
        MapData map = map();
        map.tiles().set(map.playerSpawn(), new IndestructibleBlock(map.playerSpawn()));
        assertProblem("not on a walkable tile", map);
    }

    @Test
    void rules3And4SpawnsAreDistinct() throws Exception {
        MapData base = map();
        List<Position> enemies = new ArrayList<>(base.enemySpawns());
        enemies.set(0, base.bossSpawn());
        MapData shared = new MapData("Test", base.tiles(), base.playerSpawn(), enemies, base.bossSpawn(), base.exit(),
                List.of());
        assertProblem("share", shared);
    }

    @Test
    void rule5TheBossIsReachable() throws Exception {
        assertProblem("cannot reach the boss", map(7, "#.....E..###.#", 8, "#......E.#B###"));
    }

    @Test
    void rule5TheExitIsReachable() throws Exception {
        assertProblem("cannot reach the exit", map(1, "#P.........#X#", 2, "#..........###"));
    }

    @Test
    void rule6EveryEnemyIsReachable() throws Exception {
        // An enemy nobody can reach could never be defeated, so the map could not be won.
        assertProblem("cannot reach the enemy", map(7, "###...E......#", 8, "#E#.......B..#", 6, "#....E.E.....#",
                5, "#......E.....#"));
    }

    @Test
    void rule6BlocksThatBombsCanBreakDoNotCloseAPath() throws Exception {
        assertEquals(List.of(), validator.problems(map(7, "#.....E..DDD.#", 8, "#......E.DBD.#")));
        assertEquals(List.of(), validator.problems(map(7, "#.....E..RRR.#", 8, "#......E.RBR.#")));
    }

    @Test
    void rule6IceCanMakeATileUnreachable() {
        Reachability reach = reachability("PIIIII.", "###.###");
        var reached = reach.from(new Position(0, 0));
        assertTrue(reached.contains(new Position(6, 0)), "slides to the far side");
        assertFalse(reached.contains(new Position(3, 1)), "cannot turn on the ice");
    }

    @Test
    void aSlideStopsBeforeABlockAndContinuesOnceItIsBroken() {
        Reachability reach = reachability("PII#", "..#.");
        assertTrue(reach.from(new Position(0, 0)).contains(new Position(2, 0)));
        Reachability breakable = reachability("PIID.", "#####", "#####");
        assertTrue(breakable.from(new Position(0, 0)).contains(new Position(4, 0)));
        Reachability side = reachability("PIID.", "##.##", "#####");
        assertTrue(side.from(new Position(0, 0)).contains(new Position(2, 1)),
                "the unbroken block stops the player next to the gap");
    }

    @Test
    void rule6TheWayBackFromAnEnemyOrTheBossMustExist() throws Exception {
        // From row 2 the player drops onto the ice and can leave it to both sides, but coming
        // back it slides past the opening, so the exit can never be reached again.
        MapData trap = new TextMapLoader().parse("Test", List.of(
                "##############",
                "#P.......X####",
                "#####.########",
                "#B.IIIII.EEEE#",
                "##########D###",
                "##########E###",
                "##############",
                "##############",
                "##############",
                "##############"));
        assertProblem("to the exit", trap);
    }

    @Test
    void theRemoteDetonatorIsGuaranteed() throws Exception {
        assertProblem("Remote Detonator", map(3, "#............#"));
        assertEquals(List.of(), validator.problems(map(3, "#...r........#")), "F06.3 #9: placed on the map");
    }

    private void assertProblem(String expected, MapData map) {
        InvalidMapException e = assertThrows(InvalidMapException.class, () -> validator.validate(map));
        assertTrue(e.getMessage().contains(expected), e.getMessage());
    }

    /** {@link #VALID} with some rows replaced: row number, row, row number, row, and so on. */
    private static MapData map(Object... replacements) throws MapLoadException {
        String[] rows = VALID.clone();
        for (int i = 0; i < replacements.length; i += 2) {
            rows[(Integer) replacements[i]] = (String) replacements[i + 1];
        }
        return new TextMapLoader().parse("Test", Arrays.asList(rows));
    }

    private static Reachability reachability(String... rows) {
        TileFactory factory = new TileFactory();
        Grid<Tile> grid = Grid.of(rows[0].length(), rows.length,
                p -> factory.fromSymbol(rows[p.y()].charAt(p.x()), p).orElseGet(FloorTile::new));
        return new Reachability(grid.width(), grid.height(), grid::get);
    }
}
