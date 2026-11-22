package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import nangorblast.core.InputEvent;

/** Key mapping of the JavaFX view (B01). Needs no JavaFX toolkit, so it runs on every machine. */
class GuiLauncherTest {

    @Test
    void lettersBecomeCharacterEvents() {
        assertEquals(Optional.of(InputEvent.of('w')), GuiLauncher.toInput(press(KeyCode.W, "w")));
        assertEquals(Optional.of(InputEvent.of('1')), GuiLauncher.toInput(press(KeyCode.DIGIT1, "1")));
    }

    @Test
    void namedKeysBecomeKeyEvents() {
        assertEquals(Optional.of(InputEvent.of(InputEvent.Key.UP)), GuiLauncher.toInput(press(KeyCode.UP, "")));
        assertEquals(Optional.of(InputEvent.of(InputEvent.Key.ENTER)), GuiLauncher.toInput(press(KeyCode.ENTER, "\r")));
        assertEquals(Optional.of(InputEvent.of(InputEvent.Key.ESCAPE)),
                GuiLauncher.toInput(press(KeyCode.ESCAPE, "")));
    }

    @Test
    void keysWithoutTextAreIgnored() {
        assertTrue(GuiLauncher.toInput(press(KeyCode.SHIFT, "")).isEmpty());
        assertTrue(GuiLauncher.toInput(press(KeyCode.F5, "")).isEmpty());
    }

    private static KeyEvent press(KeyCode code, String text) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, text, text, code, false, false, false, false);
    }
}
