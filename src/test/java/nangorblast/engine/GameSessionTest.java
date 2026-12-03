package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.Screen;
import nangorblast.core.GameState;
import nangorblast.core.InputEvent;
import nangorblast.core.InputEvent.Key;
import nangorblast.core.Position;
import nangorblast.core.Rules;

class GameSessionTest {

    private GameSession session;

    @BeforeEach
    void setUp() {
        GameConfig config = TestSupport.config();
        session = new GameSession(new GameInitializer(Wiring.defaultModules(), 1, 1), config.keyBindings(),
                TestSupport.WHITE_GLACIER);
    }

    @Test
    void startsInTheMainMenu() {
        GameSnapshot s = session.snapshot();
        assertEquals(GameState.MENU, s.state(), "F09.1.2 #1");
        assertEquals(Screen.MAIN_MENU, s.screen());
        assertEquals(java.util.List.of("Start Game", "How to Play", "Map Maker", "Exit"), s.menuOptions(), "F09.1.1");
        assertFalse(s.hasMap());
    }

    @Test
    void invalidMenuInputShowsAnErrorAndKeepsTheMenu() {
        press('x');
        GameSnapshot s = session.snapshot();
        assertEquals(Screen.MAIN_MENU, s.screen(), "F09.1.2 #6");
        assertTrue(s.messageIsError());
        assertTrue(s.message().contains("'x'"));
        press('9');
        assertEquals(Screen.MAIN_MENU, session.snapshot().screen());
    }

    @Test
    void startGameEntersPlaying() {
        press('1');
        press(Key.ENTER); // Hard
        GameSnapshot s = session.snapshot();
        assertEquals(GameState.PLAYING, s.state(), "F09.1.2 #3");
        assertEquals(Screen.GAME, s.screen());
        assertEquals(Rules.START_TIMER_SECONDS, s.timeLeft());
        assertEquals(Rules.MAP_WIDTH * Rules.MAP_HEIGHT, s.cells().size());
        assertEquals("", s.message(), "the earlier error is cleared");
    }

    @Test
    void arrowsAndEnterChooseToo() {
        press(Key.DOWN);
        assertEquals(1, session.snapshot().selectedOption());
        press(Key.ENTER);
        GameSnapshot s = session.snapshot();
        assertEquals(Screen.HOW_TO_PLAY, s.screen(), "F09.1.2 #4");
        assertTrue(s.lines().stream().anyMatch(l -> l.contains("Place bomb")), "controls listed");
        press('q');
        assertTrue(session.snapshot().messageIsError(), "invalid key on How to Play");
        press(Key.ESCAPE);
        assertEquals(Screen.MAIN_MENU, session.snapshot().screen());
    }

    @Test
    void exitStopsTheProgram() {
        press('4');
        assertFalse(session.isRunning(), "F09.1.2 #5");
    }

    @Test
    void closingTheWindowStopsTheProgramFromAnyScreen() {
        press('1');
        press(Key.ENTER); // Hard
        press(Key.CLOSE);
        assertFalse(session.isRunning());
    }

    @Test
    void pauseFreezesTheGameAndResumeContinues() {
        press('1');
        press(Key.ENTER); // Hard
        session.tick(2.0);
        int before = session.snapshot().timeLeft();
        press('p');
        assertEquals(GameState.PAUSED, session.snapshot().state());
        for (int i = 0; i < 100; i++) {
            session.tick(1.0);
        }
        assertEquals(before, session.snapshot().timeLeft(), "F09.5: timer frozen");
        press('p');
        assertEquals(GameState.PLAYING, session.snapshot().state());
        session.tick(1.0);
        assertEquals(before - 1, session.snapshot().timeLeft(), "continues from the prior state");
    }

    @Test
    void movementKeysMoveThePlayerAndArrowsWorkInSinglePlayer() {
        press('1');
        press(Key.ENTER); // Hard
        Position start = session.game().player().position();
        press('s'); // down: (1,2) is floor
        session.tick(0.5);
        assertEquals(start.translate(nangorblast.core.Direction.DOWN), session.game().player().position());
        press(Key.UP);
        session.tick(0.5);
        assertEquals(start, session.game().player().position());
    }

    @Test
    void pauseMenuRestartResetsTheGame() {
        press('1');
        press(Key.ENTER); // Hard
        session.tick(5);
        press(Key.ESCAPE);
        press('2');
        GameSnapshot s = session.snapshot();
        assertEquals(GameState.PLAYING, s.state());
        assertEquals(Rules.START_TIMER_SECONDS, s.timeLeft(), "F00.4 #2");
    }

    @Test
    void pauseMenuReturnsToTheMainMenu() {
        press('1');
        press(Key.ENTER); // Hard
        press('p');
        press('3');
        assertEquals(Screen.MAIN_MENU, session.snapshot().screen());
        assertEquals(GameState.MENU, session.snapshot().state());
    }

    @Test
    void timeoutShowsTheGameOverScreenWithTheFinalScore() {
        press('1');
        press(Key.ENTER); // Hard
        for (int i = 0; i < Rules.START_TIMER_SECONDS + 1; i++) {
            session.tick(1.0);
        }
        GameSnapshot s = session.snapshot();
        assertEquals(GameState.LOSE, s.state());
        assertEquals(Screen.GAME_OVER, s.screen());
        assertTrue(s.lines().contains("Final score: 0"), "F08.1 #6");
        press('1'); // Play Again
        assertEquals(GameState.PLAYING, session.snapshot().state());
    }

    @Test
    void anInvalidMapShowsAnErrorAndDoesNotStart() {
        GameSession broken = new GameSession(new GameInitializer(Wiring.defaultModules(), 1, 1),
                TestSupport.config().keyBindings(), Path.of("config", "does-not-exist.map"));
        broken.handle(InputEvent.of('1'));
        broken.handle(InputEvent.of(InputEvent.Key.ENTER)); // Hard
        GameSnapshot s = broken.snapshot();
        assertEquals(Screen.MAIN_MENU, s.screen(), "F00.3 #7");
        assertTrue(s.messageIsError());
        assertTrue(s.message().startsWith("Cannot start"));
    }

    @Test
    void snapshotsAreNumberedInOrder() {
        long a = session.snapshot().sequence();
        long b = session.snapshot().sequence();
        assertNotEquals(a, b);
        assertTrue(b > a);
    }

    private void press(char c) {
        session.handle(InputEvent.of(c));
    }

    private void press(Key key) {
        session.handle(InputEvent.of(key));
    }
}
