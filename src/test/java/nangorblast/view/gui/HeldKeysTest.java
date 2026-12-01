package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import javafx.scene.input.KeyCode;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.core.InputEvent;
import nangorblast.engine.GameConfig;

/** B04: both players can hold a movement key at the same time in the window. */
class HeldKeysTest {

    private static final InputEvent W = InputEvent.of('w');
    private static final InputEvent UP = InputEvent.of(InputEvent.Key.UP);

    private HeldKeys held;

    @BeforeEach
    void setUp() throws Exception {
        held = new HeldKeys(GameConfig.load(GameConfig.DEFAULT_PATH).keyBindings());
    }

    @Test
    void bothPlayersMovementKeysStayDownTogether() {
        held.press(KeyCode.W, W);
        held.press(KeyCode.UP, UP);
        assertEquals(List.of(W, UP), List.copyOf(held.movement()));
        held.release(KeyCode.W);
        assertEquals(List.of(UP), List.copyOf(held.movement()));
    }

    @Test
    void actionKeysAreNotRepeated() {
        held.press(KeyCode.B, InputEvent.of('b'));
        held.press(KeyCode.P, InputEvent.of('p'));
        held.press(KeyCode.Z, InputEvent.of('z'));
        assertTrue(held.movement().isEmpty());
    }

    @Test
    void losingTheFocusReleasesEverything() {
        held.press(KeyCode.W, W);
        held.clear();
        assertTrue(held.movement().isEmpty());
    }
}
