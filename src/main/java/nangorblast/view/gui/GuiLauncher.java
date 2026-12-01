package nangorblast.view.gui;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.GameSnapshot;
import nangorblast.core.InputEvent;
import nangorblast.engine.GameConfig;
import nangorblast.engine.GameLoop;
import nangorblast.input.KeyBindings;

/**
 * Starts the JavaFX view (bonus B01). The same {@link GameLoop} as the CLI runs on its own
 * {@code game-loop} thread; the JavaFX application thread turns key presses into
 * {@link InputEvent}s and draws the latest snapshot each frame.
 */
public final class GuiLauncher {

    private static final Logger LOG = LoggerFactory.getLogger(GuiLauncher.class);

    private static final double NANOS_PER_SECOND = 1e9;

    /** Handed to the JavaFX application, which JavaFX must create through a no-argument constructor. */
    private static volatile GameLoop pendingLoop;
    private static volatile KeyBindings pendingBindings;

    private GuiLauncher() {
    }

    /**
     * Blocks until the window closes.
     *
     * @throws IOException if JavaFX cannot start, for example when Windows Smart App Control
     *                     blocks its native libraries
     */
    public static void launch(GameLoop loop, GameConfig config) throws IOException, InterruptedException {
        pendingLoop = Objects.requireNonNull(loop, "loop");
        pendingBindings = config.keyBindings();
        try {
            Application.launch(App.class);
        } catch (RuntimeException e) {
            LOG.error("JavaFX failed to start", e);
            throw new IOException("JavaFX could not start (" + rootMessage(e) + "). If Windows reports that an "
                    + "Application Control policy blocked a JavaFX DLL, Smart App Control is blocking JavaFX; "
                    + "play in the terminal instead (run without --gui).", e);
        } finally {
            loop.stop();
        }
        if (!loop.awaitFinish(2, TimeUnit.SECONDS)) {
            LOG.warn("Game loop did not stop within 2 s");
        }
    }

    private static String rootMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getMessage();
    }

    /** Maps a JavaFX key press to an {@link InputEvent}; empty for keys the game ignores. */
    static Optional<InputEvent> toInput(KeyEvent e) {
        InputEvent.Key key = switch (e.getCode()) {
            case UP -> InputEvent.Key.UP;
            case DOWN -> InputEvent.Key.DOWN;
            case LEFT -> InputEvent.Key.LEFT;
            case RIGHT -> InputEvent.Key.RIGHT;
            case ENTER -> InputEvent.Key.ENTER;
            case ESCAPE -> InputEvent.Key.ESCAPE;
            case BACK_SPACE -> InputEvent.Key.BACKSPACE;
            case TAB -> InputEvent.Key.TAB;
            default -> null;
        };
        if (key != null) {
            return Optional.of(InputEvent.of(key));
        }
        String text = e.getText();
        if (text != null && text.length() == 1 && e.getCode() != KeyCode.UNDEFINED) {
            return Optional.of(InputEvent.of(text.charAt(0)));
        }
        return Optional.empty();
    }

    /** The JavaFX application. Public because JavaFX instantiates it reflectively. */
    public static final class App extends Application {

        private final GuiRenderer renderer = new GuiRenderer();
        private final HeldKeys held = new HeldKeys(pendingBindings);

        @Override
        public void start(Stage stage) {
            GameLoop loop = pendingLoop;
            Canvas canvas = new Canvas(GuiRenderer.WIDTH, GuiRenderer.HEIGHT);
            Scene scene = new Scene(new StackPane(canvas));
            scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                toInput(e).ifPresent(input -> {
                    held.press(e.getCode(), input);
                    loop.submit(input);
                });
                e.consume();
            });
            scene.addEventFilter(KeyEvent.KEY_RELEASED, e -> held.release(e.getCode()));
            stage.focusedProperty().addListener((observable, before, focused) -> held.clear());
            stage.setOnCloseRequest(e -> loop.submit(InputEvent.of(InputEvent.Key.CLOSE)));
            stage.setTitle("Nangor Blast");
            stage.setResizable(false);
            stage.setScene(scene);

            new AnimationTimer() {
                @Override
                public void handle(long now) {
                    if (loop.isFinished()) {
                        stop();
                        Platform.exit();
                        return;
                    }
                    GameSnapshot s = loop.latestSnapshot();
                    if (s.screen() == GameSnapshot.Screen.GAME) {
                        held.movement().forEach(loop::submit);
                    }
                    // Every frame, not only for new snapshots: movement glides between two of them.
                    renderer.draw(canvas.getGraphicsContext2D(), s, now / NANOS_PER_SECOND);
                }
            }.start();

            stage.show();
            loop.start();
            LOG.info("GUI started");
        }
    }
}
