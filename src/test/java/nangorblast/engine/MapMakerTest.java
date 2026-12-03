package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.Screen;
import nangorblast.core.GameState;
import nangorblast.core.InputEvent;
import nangorblast.core.InputEvent.Key;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;

/** B03: the Map Maker screen. Works in a temporary folder, never in config/. */
class MapMakerTest {

    @TempDir
    private Path dir;
    private GameSession session;

    @BeforeEach
    void setUp() throws Exception {
        Path map = Files.copy(TestSupport.WHITE_GLACIER, dir.resolve("white-glacier.map"));
        session = new GameSession(new GameInitializer(Wiring.defaultModules(), 1, 1),
                TestSupport.config().keyBindings(), map);
        type("3");
    }

    @Test
    void opensFromTheMenuWithTheConfiguredMap() {
        GameSnapshot s = session.snapshot();
        assertEquals(Screen.MAP_EDITOR, s.screen());
        assertEquals(GameState.MENU, s.state());
        assertEquals(Rules.MAP_WIDTH * Rules.MAP_HEIGHT, s.cells().size());
        assertEquals(SpriteId.PLAYER, s.cell(1, 1));
        assertEquals(SpriteId.BOSS, s.cell(9, 7));
        assertEquals(Rules.MAP_WIDTH + 1, s.selectedOption(), "cursor on (1,1)");
        press(Key.ESCAPE);
        assertEquals(Screen.MAIN_MENU, session.snapshot().screen());
    }

    @Test
    void theCursorMovesAndWrapsAround() {
        press(Key.RIGHT);
        press(Key.DOWN);
        assertEquals(2 * Rules.MAP_WIDTH + 2, session.snapshot().selectedOption());
        press(Key.UP);
        press(Key.UP);
        press(Key.UP);
        assertEquals((Rules.MAP_HEIGHT - 1) * Rules.MAP_WIDTH + 2, session.snapshot().selectedOption());
    }

    @Test
    void paintsWithTheSelectedBrush() {
        press(Key.DOWN);                // (1,2) is floor
        type("ee ");                    // brush 3: Destructible Block
        assertTrue(session.snapshot().lines().get(0).contains("Destructible"));
        assertEquals(SpriteId.DESTRUCTIBLE, session.snapshot().cell(1, 2));
        type("qq");
        press(Key.ENTER);               // brush 1: Indestructible Block
        assertEquals(SpriteId.WALL, session.snapshot().cell(1, 2));
        type("q");
        assertTrue(session.snapshot().lines().get(0).contains("Heart"), "brushes wrap around");
    }

    @Test
    void anInvalidMapIsRefusedWithTheReason() {
        type("n");
        type("v");
        assertTrue(session.snapshot().messageIsError());
        type("s");
        assertTrue(session.snapshot().message().startsWith("Not saved: "), session.snapshot().message());
        assertFalse(Files.exists(dir.resolve("custom-1.map")));
        type("p");
        assertEquals(Screen.MAP_EDITOR, session.snapshot().screen(), "B03: not playable");
    }

    @Test
    void savesAndLoadsThreeSlots() {
        type("v");
        assertFalse(session.snapshot().messageIsError(), session.snapshot().message());
        type("2s");
        assertTrue(Files.exists(dir.resolve("custom-2.map")));
        type("nl");
        assertEquals(SpriteId.PLAYER, session.snapshot().cell(1, 1), "loaded again");
        type("3l");
        assertTrue(session.snapshot().message().contains("Slot 3 is empty"));
    }

    @Test
    void playsTheCustomMapAndRestartsIt() {
        press(Key.DOWN);
        type("eeee ");                  // brush 5: ice on (1,2)
        type("p");
        press(Key.ENTER);               // Hard
        GameSnapshot s = session.snapshot();
        assertEquals(GameState.PLAYING, s.state(), s.message());
        assertEquals(SpriteId.ICE, s.cell(1, 2));
        type("p2");                     // pause, Restart
        assertEquals(SpriteId.ICE, session.snapshot().cell(1, 2), "F00.4: the same map again");
        type("p3");                     // pause, Main Menu
        type("1");
        press(Key.ENTER);               // Hard
        assertEquals(SpriteId.FLOOR, session.snapshot().cell(1, 2), "Start Game plays the configured map");
    }

    @Test
    void theDraftSurvivesAVisitToTheMenu() {
        press(Key.DOWN);
        type(" ");
        press(Key.ESCAPE);
        type("3");
        assertEquals(SpriteId.WALL, session.snapshot().cell(1, 2));
    }

    @Test
    void unknownKeysShowAnError() {
        type("z");
        assertTrue(session.snapshot().messageIsError());
        press(Key.TAB);
        assertTrue(session.snapshot().messageIsError());
        type("9");
        assertTrue(session.snapshot().messageIsError());
    }

    @Test
    void headerLinesFitTheTerminalPanel() {
        session.snapshot().lines().forEach(line -> assertTrue(line.length() <= 45, line));
    }

    private void type(String keys) {
        for (char c : keys.toCharArray()) {
            session.handle(InputEvent.of(c));
        }
    }

    private void press(Key key) {
        session.handle(InputEvent.of(key));
    }
}
