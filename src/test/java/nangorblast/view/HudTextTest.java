package nangorblast.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
    void onTheGameOverMenuTheHintDoesNotMentionPause() {
        for (int i = 0; i <= Rules.START_TIMER_SECONDS; i++) {
            session.tick(1.0);
        }
        assertEquals("Press 1-3, or use Up/Down and Enter", HudText.hint(session.snapshot()));
    }
}
