package nangorblast.view.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.virtual.DefaultVirtualTerminal;

import nangorblast.core.GameSnapshot;
import nangorblast.core.InputEvent;
import nangorblast.core.SpriteId;
import nangorblast.engine.GameConfig;
import nangorblast.engine.GameSession;
import nangorblast.engine.Wiring;

/** Renders real snapshots onto a virtual terminal; no real terminal is needed. */
class CliRendererTest {

    private TerminalScreen screen;
    private GameSession session;

    @BeforeEach
    void setUp() throws Exception {
        screen = new TerminalScreen(new DefaultVirtualTerminal(new TerminalSize(80, 26)));
        screen.startScreen();
        session = GameSession.fromConfig(Wiring.defaultModules(), GameConfig.load(GameConfig.DEFAULT_PATH));
    }

    @AfterEach
    void tearDown() throws IOException {
        screen.stopScreen();
    }

    @Test
    void mainMenuShowsTheOptions() throws IOException {
        String text = render(session.snapshot());
        assertTrue(text.contains("1. Start Game"));
        assertTrue(text.contains("2. How to Play"));
        assertTrue(text.contains("3. Map Maker"));
        assertTrue(text.contains("4. Exit"));
    }

    @Test
    void gameScreenShowsHudAndTheMapWithDesignGlyphs() throws IOException {
        session.handle(InputEvent.of('1'));
        session.handle(InputEvent.of(InputEvent.Key.ENTER)); // Hard
        String text = render(session.snapshot());
        assertTrue(text.contains("LIVES 3"), "lives");
        assertTrue(text.contains("SCORE 0000"), "score");
        assertTrue(text.contains("TIME 300"), "timer");
        assertTrue(text.contains("BOMB NOR"), "F02.3 #3 selected bomb");
        assertTrue(text.contains("MANTIS HP 8/8"), "boss");
        // Row 2 of the White Glacier layout, each tile two characters wide.
        assertTrue(text.contains("# P . . I . . . D . . . X #"), text);
        assertTrue(text.contains("# # # # # # # # # # # # # #"));
    }

    @Test
    void eachBombTypeHasItsOwnGlyphOnTheMap() throws IOException {
        // F02.3 #10. Bombs on three floor tiles of row 2: x = 2, 3, and 5.
        session.handle(InputEvent.of('1'));
        session.handle(InputEvent.of(InputEvent.Key.ENTER)); // Hard
        GameSnapshot s = session.snapshot();
        List<SpriteId> cells = new ArrayList<>(s.cells());
        cells.set(s.width() + 2, SpriteId.BOMB_NORMAL);
        cells.set(s.width() + 3, SpriteId.BOMB_PUMPED);
        cells.set(s.width() + 5, SpriteId.BOMB_REMOTE);
        GameSnapshot withBombs = new GameSnapshot(s.sequence(), s.state(), s.screen(), s.width(), s.height(),
                cells, s.players(), s.boss(), s.score(), s.timeLeft(), s.menuTitle(), s.menuOptions(),
                s.selectedOption(), s.lines(), s.message(), s.messageIsError());
        String text = render(withBombs);
        assertTrue(text.contains("# P o O I @ . . D . . . X #"), text);
    }

    @Test
    void pauseShowsTheOverlayMenu() throws IOException {
        session.handle(InputEvent.of('1'));
        session.handle(InputEvent.of(InputEvent.Key.ENTER)); // Hard
        session.handle(InputEvent.of('p'));
        String text = render(session.snapshot());
        assertTrue(text.contains("PAUSED"));
        assertTrue(text.contains("1. Resume"));
        assertTrue(text.contains("2. Restart"));
        assertTrue(text.contains("3. Main Menu"));
    }

    @Test
    void mapMakerShowsTheDraftTheBrushAndTheMessage() throws IOException {
        session.handle(InputEvent.of('3'));
        session.handle(InputEvent.of('v'));
        String text = render(session.snapshot());
        assertTrue(text.contains("BRUSH #  Indestructible Block"), text);
        assertTrue(text.contains("# P . . I . . . D . . . X #"), text);
        assertTrue(text.contains("The map is valid."), text);
        assertTrue(text.contains("Esc to return to the menu"), text);
    }

    @Test
    void theModeMenuDescribesEveryMode() throws IOException {
        session.handle(InputEvent.of('1'));
        String text = render(session.snapshot());
        assertTrue(text.contains("Easy: enemies at half speed, Mantis 4 HP"), text);
        assertTrue(text.contains("4. Hard"), text);
        assertTrue(text.contains("N A N G O R"), "under the logo");
    }

    @Test
    void howToPlayListsTheControls() throws IOException {
        session.handle(InputEvent.of('2'));
        String text = render(session.snapshot());
        assertTrue(text.contains("HOW TO PLAY"));
        assertTrue(text.contains("Place bomb"));
        assertTrue(text.contains("Press Enter or Esc"));
    }

    @Test
    void lanternaKeysBecomeInputEvents() {
        assertEquals(InputEvent.of('w'), CliView.toInput(new KeyStroke('w', false, false)));
        assertEquals(InputEvent.of(InputEvent.Key.UP), CliView.toInput(new KeyStroke(KeyType.ArrowUp)));
        assertEquals(InputEvent.of(InputEvent.Key.CLOSE), CliView.toInput(new KeyStroke('c', true, false)));
        assertEquals(InputEvent.of(InputEvent.Key.CLOSE), CliView.toInput(new KeyStroke(KeyType.EOF)));
        assertEquals(InputEvent.of(InputEvent.Key.OTHER), CliView.toInput(new KeyStroke(KeyType.F5)));
    }

    private String render(GameSnapshot snapshot) throws IOException {
        new CliRenderer().draw(screen.newTextGraphics(), screen.getTerminalSize(), snapshot);
        screen.refresh();
        StringBuilder out = new StringBuilder();
        TerminalSize size = screen.getTerminalSize();
        for (int row = 0; row < size.getRows(); row++) {
            for (int col = 0; col < size.getColumns(); col++) {
                out.append(screen.getFrontCharacter(col, row).getCharacterString());
            }
            out.append('\n');
        }
        return out.toString();
    }
}
