package nangorblast.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.core.MapData;
import nangorblast.core.MapLoadException;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;

/** F00.2, F07.1, F07.2: the map file (W-01). */
class TextMapLoaderTest {

    private static final Path WHITE_GLACIER = Path.of("config", "white-glacier.map");

    /** F07.3.4, copied row by row from the spec table. */
    private static final String[] SPEC = {
        "##############",
        "#P..I...D...X#",
        "#.##I##.##.E.#",
        "#.E.I....I...#",
        "###.###.###..#",
        "#D..I...D.E..#",
        "#.##.###.##..#",
        "#...I....B...#",
        "#E..D....I..E#",
        "##############",
    };

    private final TextMapLoader loader = new TextMapLoader();

    @Test
    void whiteGlacierHasExactlyTheSpecLayout() throws Exception {
        MapData map = loader.load(WHITE_GLACIER);
        assertEquals("White Glacier", map.name());
        for (Position p : map.tiles().positions()) {
            SpriteId expected = switch (SPEC[p.y()].charAt(p.x())) {
                case '#' -> SpriteId.WALL;
                case 'D' -> SpriteId.DESTRUCTIBLE;
                case 'I' -> SpriteId.ICE;
                case 'X' -> SpriteId.EXIT;
                default -> SpriteId.FLOOR; // spawns stand on floor
            };
            assertEquals(expected, map.tiles().get(p).sprite(), "F07.1 #5 at " + p);
        }
        assertEquals(new Position(1, 1), map.playerSpawn());
        assertEquals(new Position(9, 7), map.bossSpawn());
        assertEquals(new Position(12, 1), map.exit());
        assertEquals(List.of(new Position(11, 2), new Position(2, 3), new Position(10, 5), new Position(1, 8),
                new Position(12, 8)), map.enemySpawns());
        assertTrue(map.items().isEmpty());
    }

    @Test
    void everyTileSymbolBecomesItsClass() throws Exception {
        MapData map = loader.parse("Test", List.of("#DRI.", "PBX.."));
        assertInstanceOf(IndestructibleBlock.class, map.tiles().get(new Position(0, 0)));
        assertInstanceOf(DestructibleBlock.class, map.tiles().get(new Position(1, 0)));
        assertInstanceOf(ReinforcedBlock.class, map.tiles().get(new Position(2, 0)));
        assertInstanceOf(IceTile.class, map.tiles().get(new Position(3, 0)));
        assertInstanceOf(FloorTile.class, map.tiles().get(new Position(4, 0)));
        assertInstanceOf(ExitTile.class, map.tiles().get(new Position(2, 1)));
    }

    @Test
    void powerUpSymbolsBecomeItemsOnFloor() throws Exception {
        MapData map = loader.parse("Test", List.of("+fsrh", "PBX.."));
        assertEquals(List.of(SpriteId.POWERUP_BOMB, SpriteId.POWERUP_FIRE, SpriteId.POWERUP_SPEED,
                SpriteId.POWERUP_REMOTE, SpriteId.POWERUP_HEART), map.items().stream().map(e -> e.sprite()).toList());
        assertTrue(map.tiles().get(new Position(0, 0)).isWalkable());
    }

    @Test
    void everyLoadBuildsNewTiles() throws Exception {
        Position block = new Position(8, 1);
        assertNotSame(loader.load(WHITE_GLACIER).tiles().get(block), loader.load(WHITE_GLACIER).tiles().get(block));
    }

    @Test
    void unknownSymbolsAreRejectedWithTheirPlace() {
        // Symbols of other maps (F07.3.1 to F07.3.5) are out of scope, so they are unknown too.
        for (char symbol : "?WSGgHL*!".toCharArray()) {
            String message = assertThrows(MapLoadException.class,
                    () -> loader.parse("Test", List.of("PBX", ".." + symbol))).getMessage();
            assertTrue(message.contains("row 2, column 3"), message);
        }
    }

    @Test
    void theMapNeedsExactlyOnePlayerBossAndExit() {
        for (String row : List.of("PPBX", ".BX.", "PBBX", "P.X.", "PBXX", "PB..")) {
            assertThrows(MapLoadException.class, () -> loader.parse("Test", List.of(row)), row);
        }
    }

    @Test
    void brokenFilesAreRejected(@TempDir Path dir) throws IOException {
        assertThrows(MapLoadException.class, () -> loader.load(dir.resolve("missing.map")));
        assertThrows(MapLoadException.class, () -> loader.load(dir), "a folder");
        Path empty = Files.writeString(dir.resolve("empty.map"), "\n\n");
        assertThrows(MapLoadException.class, () -> loader.load(empty));
        Path uneven = Files.writeString(dir.resolve("uneven.map"), "PBX\n..\n");
        assertThrows(MapLoadException.class, () -> loader.load(uneven));
        Path binary = Files.write(dir.resolve("binary.map"), new byte[] {(byte) 0xC3, 0x28, 0x00});
        assertThrows(MapLoadException.class, () -> loader.load(binary));
    }

    @Test
    void windowsLineEndsAndByteOrderMarkAreAccepted(@TempDir Path dir) throws Exception {
        Path file = Files.writeString(dir.resolve("ice-cave.map"), "﻿PBX\r\n...\r\n");
        MapData map = loader.load(file);
        assertEquals(3, map.tiles().width());
        assertEquals("Ice Cave", map.name());
    }
}
