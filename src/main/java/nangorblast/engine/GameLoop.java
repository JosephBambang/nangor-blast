package nangorblast.engine;

import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.GameSnapshot;
import nangorblast.core.InputEvent;

/**
 * The {@code game-loop} thread: a fixed-timestep loop and the only writer of game state.
 *
 * <p>Concurrency design (F09.3): other threads talk to it through two lock-free channels.
 * Input threads {@link #submit} key presses into a {@link ConcurrentLinkedQueue}; each tick
 * drains it in arrival order, advances the game by a fixed {@code dt}, and publishes an
 * immutable {@link GameSnapshot} through an {@link AtomicReference} for render threads. No
 * lock is shared, so the loop cannot deadlock, and no model object is reachable from another
 * thread, so there are no data races.
 */
public final class GameLoop {

    private static final Logger LOG = LoggerFactory.getLogger(GameLoop.class);
    public static final String THREAD_NAME = "game-loop";
    /** After falling this many ticks behind (a long GC pause), skip the backlog instead of catching up. */
    private static final int MAX_LAG_TICKS = 5;
    /** Far above human typing or key repeat (about 30 per second). */
    static final int MAX_INPUTS_PER_TICK = 32;

    private final GameSession session;
    private final double dt;
    private final long tickNanos;
    private final Queue<InputEvent> inputs = new ConcurrentLinkedQueue<>();
    private final AtomicReference<GameSnapshot> latest = new AtomicReference<>();
    private final AtomicReference<Throwable> failure = new AtomicReference<>();
    private final AtomicLong ticks = new AtomicLong();
    private final CountDownLatch finished = new CountDownLatch(1);
    private volatile boolean stopRequested;
    private Thread thread;

    public GameLoop(GameSession session, int tickRate) {
        this.session = Objects.requireNonNull(session, "session");
        if (tickRate <= 0) {
            throw new IllegalArgumentException("tickRate must be positive: " + tickRate);
        }
        this.dt = 1.0 / tickRate;
        this.tickNanos = TimeUnit.SECONDS.toNanos(1) / tickRate;
        latest.set(session.snapshot());
    }

    /** Thread-safe: queues a key press for the next tick. */
    public void submit(InputEvent event) {
        inputs.offer(Objects.requireNonNull(event, "event"));
    }

    /** Thread-safe: the most recent snapshot. */
    public GameSnapshot latestSnapshot() {
        return latest.get();
    }

    /** Thread-safe: ticks run so far. */
    public long tickCount() {
        return ticks.get();
    }

    public synchronized void start() {
        if (thread != null) {
            throw new IllegalStateException("already started");
        }
        thread = new Thread(this::run, THREAD_NAME);
        thread.start();
    }

    /** Thread-safe: asks the loop to stop after the current tick. */
    public void stop() {
        stopRequested = true;
    }

    public boolean isFinished() {
        return finished.getCount() == 0;
    }

    /** Waits until the loop ends because of Exit, {@link #stop()}, or an error. */
    public boolean awaitFinish(long timeout, TimeUnit unit) throws InterruptedException {
        return finished.await(timeout, unit);
    }

    public void awaitFinish() throws InterruptedException {
        finished.await();
    }

    /** The error that ended the loop, if any. */
    public Optional<Throwable> failure() {
        return Optional.ofNullable(failure.get());
    }

    private void run() {
        LOG.info("Game loop started: dt={} s", dt);
        long next = System.nanoTime();
        try {
            while (!stopRequested && session.isRunning()) {
                step();
                next += tickNanos;
                long wait = next - System.nanoTime();
                if (wait > 0) {
                    LockSupport.parkNanos(wait);
                } else if (-wait > MAX_LAG_TICKS * tickNanos) {
                    next = System.nanoTime();
                }
            }
        } catch (RuntimeException | Error e) {
            LOG.error("Game loop crashed", e);
            failure.set(e);
        } finally {
            LOG.info("Game loop stopped after {} ticks", ticks.get());
            finished.countDown();
        }
    }

    /**
     * One tick: handle queued input, advance the game, publish a snapshot. At most
     * {@link #MAX_INPUTS_PER_TICK} key presses are handled per tick, so a flood of input can
     * delay keys but never stall the simulation. Package-private for tests.
     */
    void step() {
        InputEvent event;
        for (int handled = 0; handled < MAX_INPUTS_PER_TICK && (event = inputs.poll()) != null; handled++) {
            session.handle(event);
        }
        session.tick(dt);
        latest.set(session.snapshot());
        ticks.incrementAndGet();
    }
}
