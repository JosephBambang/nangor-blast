package nangorblast.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.core.GameSnapshot;
import nangorblast.core.InputEvent;
import nangorblast.core.Rules;
import nangorblast.engine.GameConfig;
import nangorblast.engine.GameSession;
import nangorblast.engine.Wiring;

/** HUD text shared by the CLI and GUI views (DESIGN.md Layout). */
class HudTextTest {

    private GameSession session;

    @BeforeEach
    void setUp() throws Exception {
        session = GameSession.fromConfig(Wiring.defaultModules(), GameConfig.load(GameConfig.DEFAULT_PATH));
        session.handle(InputEvent.of('1'));
        session.handle(InputEvent.of(InputEvent.Key.ENTER)); // Hard
    }

    @Test
    void duringPlayTheHintNamesThePauseKey() {
        assertEquals("P or Esc to pause", HudText.hint(session.snapshot()));
    }

    @Test
    void onThePauseMenuTheHintExplainsHowToChoose() {
        session.handle(InputEvent.of('p'));
        assertEquals("Press 1-3, or use Up/Down and Enter", HudText.hint(session.snapshot()));
    }

    @Test
    void theStatusLineNamesTheModeAndAHardTimer() {
        String line = HudText.statusLine(session.snapshot());
        assertTrue(line.contains("TIME 300"), line);
        assertTrue(line.endsWith("HARD"), line);
    }

    @Test
    void creativeShowsNoTimeAndNeverWarnsAboutIt() {
        session.handle(InputEvent.of('p'));
        session.handle(InputEvent.of('3')); // Main Menu
        session.handle(InputEvent.of('1'));
        session.handle(InputEvent.of('1')); // Creative
        GameSnapshot s = session.snapshot();
        String line = HudText.statusLine(s);
        assertTrue(line.contains("TIME  --"), line);
        assertTrue(line.endsWith("CREATIVE"), line);
        assertFalse(HudText.timeIsLow(s));
        assertTrue(line.length() <= 45, "fits the terminal panel: " + line);
    }

    @Test
    void onTheGameOverMenuTheHintDoesNotMentionPause() {
        for (int i = 0; i <= Rules.START_TIMER_SECONDS; i++) {
            session.tick(1.0);
        }
        assertEquals("Press 1-3, or use Up/Down and Enter", HudText.hint(session.snapshot()));
    }
}
