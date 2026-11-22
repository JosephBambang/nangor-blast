package nangorblast.core;

import java.io.IOException;
import java.util.Optional;

/** Where key presses come from: the terminal or the GUI window. */
public interface InputSource {

    /** The next pending key press, or empty if none is waiting. Never blocks. */
    Optional<InputEvent> poll() throws IOException;
}
