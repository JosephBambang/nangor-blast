package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.core.GameSnapshot;
import nangorblast.core.GameState;
import nangorblast.core.InputEvent;

class GameLoopTest {

    private static GameSession newSession() {
        return new GameSession(new GameInitializer(Wiring.defaultModules(), 1, 1),
                TestSupport.config().keyBindings(), TestSupport.WHITE_GLACIER);
    }

    @Test
    void stepDrainsCommandsInOrderAndPublishesASnapshot() {
        GameLoop loop = new GameLoop(newSession(), 30);
        long before = loop.latestSnapshot().sequence();
        loop.submit(InputEvent.of(InputEvent.Key.DOWN)); // highlight How to Play
        loop.submit(InputEvent.of(InputEvent.Key.UP));   // back to Start Game
        loop.submit(InputEvent.of(InputEvent.Key.ENTER)); // Start Game
        loop.submit(InputEvent.of(InputEvent.Key.ENTER)); // Hard
        loop.step();
        GameSnapshot s = loop.latestSnapshot();
        assertTrue(s.sequence() > before);
        assertEquals(GameState.PLAYING, s.state(), "processed in arrival order");
    }

    @Test
    void anInputFloodCannotStallATick() {
        GameLoop loop = new GameLoop(newSession(), 30);
        for (int i = 0; i < 10_000; i++) {
            loop.submit(InputEvent.of('x'));
        }
        long before = loop.tickCount();
        loop.step();
        assertEquals(before + 1, loop.tickCount());
    }

    @Test
    void runsOnANamedThreadAndStopsOnExit() throws InterruptedException {
        GameLoop loop = new GameLoop(newSession(), 60);
        loop.start();
        loop.submit(InputEvent.of('4'));
        assertTrue(loop.awaitFinish(2, TimeUnit.SECONDS));
        assertTrue(loop.failure().isEmpty());
    }

    @Test
    void gameStateIsMutatedOnlyOnTheGameLoopThread() throws InterruptedException {
        AtomicReference<String> initThread = new AtomicReference<>();
        AtomicReference<String> updateThread = new AtomicReference<>();
        GameModules base = Wiring.defaultModules();
        GameModules modules = new GameModules(base.mapLoader(), base.mapValidator(), base.playerFactory(),
                base.enemyFactory(), java.util.List.of(world -> {
                    initThread.set(Thread.currentThread().getName());
                    world.spawn(new TestSupport.Recorder(nangorblast.core.EntityKind.EFFECT,
                            new nangorblast.core.Position(2, 1), new java.util.ArrayList<>()) {
                        @Override
                        public void update(double dt, nangorblast.core.GameWorld w) {
                            updateThread.set(Thread.currentThread().getName());
                        }
                    });
                }), base.mapDesigner());
        GameSession session = new GameSession(new GameInitializer(modules, 1, 1),
                TestSupport.config().keyBindings(), TestSupport.WHITE_GLACIER);
        GameLoop loop = new GameLoop(session, 60);
        loop.start();
        loop.submit(InputEvent.of('1'));
        loop.submit(InputEvent.of(InputEvent.Key.ENTER)); // Hard
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (updateThread.get() == null && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        }
        loop.stop();
        assertTrue(loop.awaitFinish(2, TimeUnit.SECONDS));
        assertEquals(GameLoop.THREAD_NAME, initThread.get());
        assertEquals(GameLoop.THREAD_NAME, updateThread.get());
    }

    /**
     * C-03 soak test: an input thread hammers random keys while a render thread reads
     * snapshots. The loop must keep ticking with no exception and no deadlock.
     * Default 2 s; run the full 60 s with {@code ./gradlew test -Psoak=60}.
     */
    @Test
    void soakTestHasNoDeadlockOrRace() throws InterruptedException {
        long seconds = Long.parseLong(System.getProperty("soak.seconds", "2"));
        GameLoop loop = new GameLoop(newSession(), 60);
        AtomicBoolean running = new AtomicBoolean(true);
        AtomicLong frames = new AtomicLong();
        AtomicReference<Throwable> readerError = new AtomicReference<>();
        Set<String> threadNames = ConcurrentHashMap.newKeySet();

        // Keys that start, play, pause, resume, restart; never Exit (4 in the main menu is avoided).
        InputEvent[] keys = {
            InputEvent.of('1'), InputEvent.of('w'), InputEvent.of('a'), InputEvent.of('s'), InputEvent.of('d'),
            InputEvent.of('b'), InputEvent.of('e'), InputEvent.of('n'), InputEvent.of('q'), InputEvent.of('p'),
            InputEvent.of(InputEvent.Key.UP), InputEvent.of(InputEvent.Key.LEFT), InputEvent.of('x'),
        };
        Thread input = new Thread(() -> {
            Random random = new Random(7);
            threadNames.add(Thread.currentThread().getName());
            while (running.get()) {
                loop.submit(keys[random.nextInt(keys.length)]);
                // About 1000 keys per second: well above key repeat, without an unbounded backlog.
                java.util.concurrent.locks.LockSupport.parkNanos(1_000_000);
            }
        }, "input");
        Thread render = new Thread(() -> {
            threadNames.add(Thread.currentThread().getName());
            try {
                while (running.get()) {
                    GameSnapshot s = loop.latestSnapshot();
                    if (s.hasMap()) {
                        s.cell(s.width() - 1, s.height() - 1); // touches every field a view reads
                    }
                    frames.incrementAndGet();
                }
            } catch (RuntimeException e) {
                readerError.set(e);
            }
        }, "render");

        loop.start();
        input.start();
        render.start();
        long ticksAtStart = loop.tickCount();
        Thread.sleep(TimeUnit.SECONDS.toMillis(seconds)); // test harness timing, not game rules
        long ticksAtEnd = loop.tickCount();
        running.set(false);
        input.join(2000);
        render.join(2000);
        loop.stop();

        assertTrue(loop.awaitFinish(2, TimeUnit.SECONDS), "loop stopped: no deadlock");
        assertTrue(loop.failure().isEmpty(), () -> "loop error: " + loop.failure().get());
        assertTrue(readerError.get() == null, () -> "reader error: " + readerError.get());
        assertTrue(ticksAtEnd - ticksAtStart >= seconds * 30, "kept ticking: " + (ticksAtEnd - ticksAtStart));
        assertTrue(frames.get() > 0);
        assertEquals(Set.of("input", "render"), threadNames);
        assertFalse(input.isAlive() || render.isAlive());
    }
}
