package nangorblast.view.cli;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;
import com.googlecode.lanterna.terminal.Terminal;

import nangorblast.core.GameSnapshot;
import nangorblast.core.InputEvent;
import nangorblast.core.InputSource;
import nangorblast.core.View;

/**
 * The terminal view and keyboard source (Lanterna). {@link #render} runs on the {@code render}
 * thread and {@link #poll} on the {@code input} thread; Lanterna keeps output buffers and the
 * input queue separate, and neither touches the game model.
 */
public final class CliView implements View, InputSource {

    /** Which terminal to open. */
    public enum Mode {
        /** The real terminal on Linux and macOS; the emulator window where none is usable (Windows cmd, PowerShell). */
        AUTO,
        /** Always use the current text terminal. */
        TEXT,
        /** Always open Lanterna's terminal emulator window. */
        WINDOW
    }

    private static final Logger LOG = LoggerFactory.getLogger(CliView.class);
    private static final TerminalSize INITIAL_SIZE = new TerminalSize(80, 26);

    private final Terminal terminal;
    private final Screen screen;
    private final CliRenderer renderer = new CliRenderer();

    CliView(Terminal terminal) throws IOException {
        this.terminal = terminal;
        this.screen = new TerminalScreen(terminal);
        screen.startScreen();
        screen.setCursorPosition(null);
    }

    public static CliView open(Mode mode) throws IOException {
        DefaultTerminalFactory factory = new DefaultTerminalFactory()
                .setInitialTerminalSize(INITIAL_SIZE)
                .setTerminalEmulatorTitle("Nangor Blast");
        Terminal terminal = switch (mode) {
            case AUTO -> openAuto(factory);
            case TEXT -> factory.setForceTextTerminal(true).createTerminal();
            case WINDOW -> factory.createTerminalEmulator();
        };
        return new CliView(terminal);
    }

    /**
     * The real terminal where Lanterna supports it. On Windows cmd and PowerShell, Lanterna
     * needs Cygwin's {@code stty} and fails; then we open the emulator window instead.
     */
    private static Terminal openAuto(DefaultTerminalFactory factory) throws IOException {
        try {
            return factory.createTerminal();
        } catch (IOException e) {
            if (GraphicsEnvironment.isHeadless()) {
                throw e;
            }
            LOG.warn("No usable text terminal ({}); opening the terminal emulator window", e.getMessage());
            return factory.createTerminalEmulator();
        }
    }

    @Override
    public void render(GameSnapshot snapshot) throws IOException {
        TerminalSize resized = screen.doResizeIfNecessary();
        if (resized != null) {
            screen.clear();
        }
        renderer.draw(screen.newTextGraphics(), screen.getTerminalSize(), snapshot);
        screen.refresh();
    }

    @Override
    public Optional<InputEvent> poll() throws IOException {
        KeyStroke key = screen.pollInput();
        return key == null ? Optional.empty() : Optional.of(toInput(key));
    }

    static InputEvent toInput(KeyStroke key) {
        KeyType type = key.getKeyType();
        if (type == KeyType.Character) {
            char c = key.getCharacter();
            if (key.isCtrlDown() && (c == 'c' || c == 'C')) {
                return InputEvent.of(InputEvent.Key.CLOSE);
            }
            return InputEvent.of(c);
        }
        return InputEvent.of(switch (type) {
            case ArrowUp -> InputEvent.Key.UP;
            case ArrowDown -> InputEvent.Key.DOWN;
            case ArrowLeft -> InputEvent.Key.LEFT;
            case ArrowRight -> InputEvent.Key.RIGHT;
            case Enter -> InputEvent.Key.ENTER;
            case Escape -> InputEvent.Key.ESCAPE;
            case Backspace -> InputEvent.Key.BACKSPACE;
            case Tab -> InputEvent.Key.TAB;
            case EOF -> InputEvent.Key.CLOSE;
            default -> InputEvent.Key.OTHER;
        });
    }

    @Override
    public void close() throws IOException {
        try {
            screen.stopScreen();
        } finally {
            terminal.close();
        }
    }
}
