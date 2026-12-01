package nangorblast.view.gui;

import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javafx.scene.input.KeyCode;

import nangorblast.core.InputEvent;
import nangorblast.input.Action;
import nangorblast.input.KeyBindings;

/**
 * The movement keys held down right now. The operating system repeats only the last key
 * pressed, so in co-op one held key would stop the other player; the window sends every held
 * movement key on each frame instead, which lets both players move at the same time (B04).
 * Other keys act once per press and are not tracked. Used only on the JavaFX thread.
 */
final class HeldKeys {

    private static final Set<Action> MOVES =
            EnumSet.of(Action.MOVE_UP, Action.MOVE_DOWN, Action.MOVE_LEFT, Action.MOVE_RIGHT);

    private final KeyBindings bindings;
    private final Map<KeyCode, InputEvent> down = new LinkedHashMap<>();

    HeldKeys(KeyBindings bindings) {
        this.bindings = bindings;
    }

    void press(KeyCode code, InputEvent input) {
        if (bindings.lookup(input).filter(b -> MOVES.contains(b.action())).isPresent()) {
            down.put(code, input);
        }
    }

    void release(KeyCode code) {
        down.remove(code);
    }

    /** Forgets everything, for example when the window loses focus and misses the releases. */
    void clear() {
        down.clear();
    }

    Collection<InputEvent> movement() {
        return List.copyOf(down.values());
    }
}
