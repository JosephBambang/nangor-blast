package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javafx.application.Platform;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

import nangorblast.core.GameSnapshot;
import nangorblast.core.GameState;
import nangorblast.core.InputEvent;
import nangorblast.core.Rules;
import nangorblast.engine.GameConfig;
import nangorblast.engine.GameSession;
import nangorblast.engine.Wiring;
import nangorblast.view.Palette;

/**
 * Draws real snapshots of every screen on an off-screen JavaFX canvas (B01). Needs the JavaFX
 * toolkit; where it cannot start (for example when Windows Smart App Control blocks the JavaFX
 * DLLs) the tests are skipped with the reason, not failed.
 */
class GuiRendererTest {

    private static volatile String toolkitError;

    private GameSession session;

    @BeforeAll
    static void startToolkit() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
            Platform.setImplicitExit(false);
        } catch (IllegalStateException alreadyRunning) {
            started.countDown();
        } catch (Throwable e) {
            // UnsatisfiedLinkError or a RuntimeException when the native libraries are blocked.
            toolkitError = e.toString();
            return;
        }
        if (!started.await(10, TimeUnit.SECONDS)) {
            toolkitError = "JavaFX toolkit did not start within 10 s";
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        Assumptions.assumeTrue(toolkitError == null, () -> "JavaFX unavailable: " + toolkitError);
        session = GameSession.fromConfig(Wiring.defaultModules(), GameConfig.load(GameConfig.DEFAULT_PATH));
    }

    @Test
    void everyScreenDraws() throws Exception {
        save("1-main-menu", draw(session.snapshot()));
        session.handle(InputEvent.of('2'));
        save("2-how-to-play", draw(session.snapshot()));
        session.handle(InputEvent.of(InputEvent.Key.ESCAPE));
        session.handle(InputEvent.of('3'));
        save("6-map-maker", draw(session.snapshot()));
        session.handle(InputEvent.of(InputEvent.Key.ESCAPE));
        session.handle(InputEvent.of('1'));
        save("3-game", draw(session.snapshot()));
        session.handle(InputEvent.of('p'));
        GameSnapshot paused = session.snapshot();
        assertEquals(GameState.PAUSED, paused.state());
        save("4-pause", draw(paused));
        session.handle(InputEvent.of('1'));          // resume
        for (int i = 0; i <= Rules.START_TIMER_SECONDS; i++) {
            session.tick(1.0);
        }
        GameSnapshot over = session.snapshot();
        assertEquals(GameState.LOSE, over.state());
        save("5-game-over", draw(over));
    }

    @Test
    void mapTilesUseTheDesignColors() throws Exception {
        session.handle(InputEvent.of('1'));
        WritableImage image = draw(session.snapshot());
        // Top-left map tile is a wall: a block filled with {colors.wall}, sampled inside its border.
        int x = (int) (GuiRenderer.PAD + 6);
        int y = (int) (GuiRenderer.HUD_HEIGHT + 6);
        assertColor(Palette.WALL, image.getPixelReader().getColor(x, y));
    }

    private static WritableImage draw(GameSnapshot snapshot) throws Exception {
        return onFxThread(canvas -> {
            new GuiRenderer().draw(canvas.getGraphicsContext2D(), snapshot);
            return canvas.snapshot(null, null);
        });
    }

    private static <T> T onFxThread(Function<Canvas, T> job) throws Exception {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(job.apply(new Canvas(GuiRenderer.WIDTH, GuiRenderer.HEIGHT)));
            } catch (Throwable e) {
                failure.set(e);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(10, TimeUnit.SECONDS), "JavaFX thread did not finish drawing");
        if (failure.get() != null) {
            throw new AssertionError("Drawing failed", failure.get());
        }
        return result.get();
    }

    /** Writes the frame to {@code build/gui-snapshots/<name>.png} for a visual check (and the buklet). */
    private static void save(String name, WritableImage image) throws IOException {
        int w = (int) image.getWidth();
        int h = (int) image.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        PixelReader pixels = image.getPixelReader();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                out.setRGB(x, y, pixels.getArgb(x, y));
            }
        }
        Path dir = Path.of("build", "gui-snapshots");
        Files.createDirectories(dir);
        ImageIO.write(out, "png", dir.resolve(name + ".png").toFile());
    }

    private static void assertColor(String expectedHex, Color actual) {
        Color expected = Color.web(expectedHex);
        double tolerance = 2.0 / 255;
        assertTrue(Math.abs(expected.getRed() - actual.getRed()) <= tolerance
                && Math.abs(expected.getGreen() - actual.getGreen()) <= tolerance
                && Math.abs(expected.getBlue() - actual.getBlue()) <= tolerance,
                "expected " + expectedHex + " but was " + actual);
    }
}
