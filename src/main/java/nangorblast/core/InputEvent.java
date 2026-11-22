package nangorblast.core;

/**
 * One key press, independent of the terminal or GUI library that produced it.
 *
 * @param key       which key
 * @param character the typed character when {@code key} is {@link Key#CHARACTER}, else {@code '\0'}
 */
public record InputEvent(Key key, char character) {

    /** Keys the game understands. */
    public enum Key {
        CHARACTER,
        UP,
        DOWN,
        LEFT,
        RIGHT,
        ENTER,
        ESCAPE,
        BACKSPACE,
        TAB,
        /** The window or terminal was closed. */
        CLOSE,
        OTHER
    }

    public static InputEvent of(char character) {
        return new InputEvent(Key.CHARACTER, character);
    }

    public static InputEvent of(Key key) {
        return new InputEvent(key, '\0');
    }

    /** A short readable name, for error messages and key binding files. */
    public String describe() {
        return key == Key.CHARACTER ? "'" + character + "'" : key.name();
    }
}
