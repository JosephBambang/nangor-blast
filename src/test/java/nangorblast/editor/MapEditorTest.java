package nangorblast.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.core.InvalidMapException;
import nangorblast.core.MapData;
import nangorblast.core.MapDesigner.Brush;
import nangorblast.core.MapLoadException;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.world.TextMapLoader;

/** B03: drawing, checking, saving, and loading a map. */
class MapEditorTest {

    private static final Path WHITE_GLACIER = Path.of("config", "white-glacier.map");

    @TempDir
    private Path dir;
    private MapEditor editor;

    @BeforeEach
    void setUp() {
        editor = new MapEditor();
    }

    @Test
    void startsAsAWalledRoomThatIsNotPlayableYet() {
        assertEquals('#', editor.symbolAt(new Position(0, 0)));
        assertEquals('.', editor.symbolAt(new Position(1, 1)));
        assertFalse(editor.validate().isEmpty());
    }

    @Test
    void everyBrushPaintsAndHasASprite() {
        Position p = new Position(5, 5);
        for (Brush b : editor.brushes()) {
            editor.place(p, b.symbol());
            assertEquals(b.symbol(), editor.symbolAt(p));
            assertNotNull(editor.spriteAt(p), b.label());
        }
        editor.place(p, 'B');
        assertEquals(SpriteId.BOSS, editor.spriteAt(p));
    }

    @Test
    void playerBossAndExitMoveInsteadOfMultiplying() {
        for (char symbol : "PBX".toCharArray()) {
            editor.place(new Position(2, 2), symbol);
            editor.place(new Position(3, 3), symbol);
            assertEquals('.', editor.symbolAt(new Position(2, 2)), "F00.3 #2");
            assertEquals(symbol, editor.symbolAt(new Position(3, 3)));
        }
    }

    @Test
    void invalidPaintIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> editor.place(new Position(1, 1), 'Z'));
        assertThrows(IllegalArgumentException.class, () -> editor.place(new Position(14, 1), '.'));
    }

    @Test
    void anInvalidMapIsNotSavedAndSaysWhy() {
        Path file = dir.resolve("broken.map");
        InvalidMapException e = assertThrows(InvalidMapException.class, () -> editor.save(file));
        assertTrue(e.getMessage().contains("player spawn"), e.getMessage());
        assertFalse(Files.exists(file));
    }

    @Test
    void anEditedMapIsSavedLoadedAndPlayable() throws Exception {
        editor.load(WHITE_GLACIER);
        editor.place(new Position(1, 2), 'h');
        assertEquals(List.of(), editor.validate());
        Path file = dir.resolve("custom-1.map");
        editor.save(file);

        MapEditor second = new MapEditor();
        second.load(file);
        assertEquals('h', second.symbolAt(new Position(1, 2)));
        MapData map = new TextMapLoader().load(file);
        assertEquals(1, map.items().size());
        assertEquals(new Position(1, 1), map.playerSpawn());
    }

    @Test
    void aMapBuiltFromNothingCanBeValid() {
        editor.place(new Position(1, 1), 'P');
        editor.place(new Position(12, 1), 'X');
        editor.place(new Position(9, 7), 'B');
        editor.place(new Position(5, 5), 'D');
        for (int x = 3; x < 8; x++) {
            editor.place(new Position(x, 8), 'E');
        }
        assertEquals(List.of(), editor.validate());
    }

    @Test
    void whatIsOnTheMapIsWhatIsSaved() throws Exception {
        editor.load(WHITE_GLACIER);
        Path file = dir.resolve("copy.map");
        editor.save(file);
        assertEquals(Files.readAllLines(WHITE_GLACIER), Files.readAllLines(file));
    }

    @Test
    void aFailedLoadKeepsTheDraft() throws Exception {
        editor.load(WHITE_GLACIER);
        Path small = Files.writeString(dir.resolve("small.map"), "PBX\n");
        Path unknown = Files.writeString(dir.resolve("unknown.map"), ("Z".repeat(14) + "\n").repeat(10));
        Path tooLow = Files.writeString(dir.resolve("low.map"), ".".repeat(14) + "\n");
        Path tooHigh = Files.writeString(dir.resolve("high.map"), (".".repeat(14) + "\n").repeat(11));
        assertThrows(MapLoadException.class, () -> editor.load(small));
        assertThrows(MapLoadException.class, () -> editor.load(tooLow));
        assertThrows(MapLoadException.class, () -> editor.load(tooHigh));
        assertThrows(MapLoadException.class, () -> editor.load(unknown));
        assertThrows(MapLoadException.class, () -> editor.load(dir.resolve("none.map")));
        assertEquals('P', editor.symbolAt(new Position(1, 1)));
    }

    @Test
    void clearStartsOver() throws Exception {
        editor.load(WHITE_GLACIER);
        editor.clear();
        assertEquals('.', editor.symbolAt(new Position(1, 1)));
    }
}
