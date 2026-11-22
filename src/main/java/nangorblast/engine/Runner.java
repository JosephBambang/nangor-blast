package nangorblast.engine;

import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.GameSnapshot;
import nangorblast.core.InputEvent;
import nangorblast.core.InputSource;
import nangorblast.core.View;

/**
 * Runs a game with a polling input source and a view, each on its own named thread:
 * {@code input} feeds the loop, {@code game-loop} simulates, {@code render} draws.
 * Used by the terminal view; the GUI uses the JavaFX thread for input and drawing instead.
 */
public final class Runner {

    private static final Logger LOG = LoggerFactory.getLogger(Runner.class);
    private static final long IDLE_POLL_NANOS = TimeUnit.MILLISECONDS.toNanos(5);

    private Runner() {
    }

    /** Blocks until the player chooses Exit or something fails; then closes the view. */
    public static void run(GameLoop loop, InputSource input, View view, int renderFps) throws InterruptedException {
        Thread inputThread = new Thread(() -> pollInput(loop, input), "input");
        inputThread.setDaemon(true);

        ScheduledExecutorService render = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "render");
            t.setDaemon(true);
            return t;
        });
        long[] lastDrawn = {-1};
        render.scheduleAtFixedRate(() -> draw(loop, view, lastDrawn), 0, 1000L / renderFps, TimeUnit.MILLISECONDS);

        loop.start();
        inputThread.start();
        loop.awaitFinish();

        render.shutdown();
        render.awaitTermination(1, TimeUnit.SECONDS);
        inputThread.interrupt();
        try {
            view.close();
        } catch (IOException e) {
            LOG.warn("Closing the view failed", e);
        }
    }

    private static void pollInput(GameLoop loop, InputSource input) {
        try {
            while (!loop.isFinished() && !Thread.currentThread().isInterrupted()) {
                Optional<InputEvent> event = input.poll();
                if (event.isPresent()) {
                    loop.submit(event.get());
                } else {
                    LockSupport.parkNanos(IDLE_POLL_NANOS);
                }
            }
        } catch (IOException e) {
            LOG.error("Reading input failed; stopping", e);
            loop.stop();
        }
    }

    private static void draw(GameLoop loop, View view, long[] lastDrawn) {
        try {
            GameSnapshot snapshot = loop.latestSnapshot();
            if (snapshot.sequence() != lastDrawn[0]) {
                view.render(snapshot);
                lastDrawn[0] = snapshot.sequence();
            }
        } catch (IOException | RuntimeException e) {
            // Thrown out of a scheduled task, the error would be swallowed; stop the game instead.
            LOG.error("Rendering failed; stopping", e);
            loop.stop();
        }
    }
}
