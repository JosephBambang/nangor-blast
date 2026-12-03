package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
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

import nangorblast.core.BombType;
import nangorblast.core.Direction;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.BossHud;
import nangorblast.core.GameSnapshot.EntityView;
import nangorblast.core.GameSnapshot.PlayerHud;
import nangorblast.core.GameSnapshot.Screen;
import nangorblast.core.GameState;
import nangorblast.core.InputEvent;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;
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
        session.handle(InputEvent.of(InputEvent.Key.ENTER)); // Hard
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

    /** One frame with every sprite, two players, and the damage window, for a visual check. */
    @Test
    void everySpriteDraws() throws Exception {
        SpriteId[] all = SpriteId.values();
        List<SpriteId> ground = new ArrayList<>(Collections.nCopies(14 * 10, SpriteId.FLOOR));
        List<EntityView> entities = new ArrayList<>();
        for (int i = 0; i < all.length; i++) {
            Position p = new Position(1 + i % 6 * 2, 1 + i / 6 * 2);
            if (all[i].layer() == 0) {
                ground.set(p.y() * 14 + p.x(), all[i]);
            } else {
                entities.add(new EntityView(i, all[i], p, Direction.values()[i % 4], 4));
            }
        }
        GameSnapshot s = new GameSnapshot(1, GameState.PLAYING, Screen.GAME, 14, 10, ground, ground, entities,
                List.of(new PlayerHud(1, 3, BombType.PUMPED, true, 2, 4, false),
                        new PlayerHud(2, 1, BombType.REMOTE, true, 1, 1, true)),
                Optional.of(new BossHud(5, 8, 1, true)), 700, 25, "", List.of(), 0, List.of(), "", false);
        save("7-every-sprite", draw(s));
        WritableImage empty = draw(new GameSnapshot(1, GameState.PLAYING, Screen.GAME, 14, 10, ground, ground, List.of(),
                s.players(), s.boss(), 700, 25, "", List.of(), 0, List.of(), "", false));
        WritableImage full = draw(s);
        for (EntityView e : entities) {
            assertTrue(differs(empty, full, e.position()), e.sprite() + " is drawn");
        }
    }

    private static boolean differs(WritableImage a, WritableImage b, Position tile) {
        return differences(a, b, tile.x(), (int) Projection.y(tile.y()), (int) Projection.DEPTH) > 100;
    }

    /** Pixels that differ in one column, from {@code top} down. */
    private static int differences(WritableImage a, WritableImage b, int col, int top, int height) {
        int left = (int) Projection.x(col);
        int different = 0;
        for (int y = top; y < top + height; y++) {
            for (int x = left; x < left + Projection.TILE; x++) {
                if (a.getPixelReader().getArgb(x, y) != b.getPixelReader().getArgb(x, y)) {
                    different++;
                }
            }
        }
        return different;
    }

    @Test
    void aBlockInFrontCoversTheFigureBehindIt() throws Exception {
        Position figure = new Position(5, 4);
        Position wall = new Position(5, 5);
        WritableImage without = draw(scene(wall, null));
        WritableImage with = draw(scene(wall, figure));
        int raised = (int) (Projection.y(wall.y()) - Projection.BLOCK);
        assertEquals(0, differences(without, with, wall.x(), raised + 1, (int) Projection.DEPTH), "the top of the wall");
        assertTrue(differences(without, with, figure.x(), (int) Projection.y(figure.y()) - 8, 24) > 100, "the figure");
    }

    @Test
    void aFigureCoversTheBlockBehindIt() throws Exception {
        Position figure = new Position(5, 4);
        Position wall = new Position(5, 3);
        int front = (int) (Projection.y(figure.y()) - Projection.BLOCK);
        assertTrue(differences(draw(scene(wall, null)), draw(scene(wall, figure)), wall.x(), front,
                (int) Projection.BLOCK) > 100, "the head is drawn over the front of the wall");
    }

    @Test
    void figuresInTheFirstAndLastRowAreDrawn() throws Exception {
        for (int row : new int[] {0, 9}) { // a Map Maker map may have no walls around it
            Position figure = new Position(5, row);
            Position wall = new Position(1, 1);
            assertTrue(differs(draw(scene(wall, null)), draw(scene(wall, figure)), figure), "row " + row);
        }
    }

    @Test
    void aWarningLiesUnderTheFigureOnIt() throws Exception {
        Position p = new Position(5, 4);
        EntityView player = new EntityView(1, SpriteId.PLAYER, p, Direction.DOWN, 4);
        EntityView warning = new EntityView(2, SpriteId.WARNING, p, Direction.DOWN, 0);
        List<SpriteId> floor = Collections.nCopies(14 * 10, SpriteId.FLOOR);
        WritableImage alone = draw(snapshot(floor, List.of(player)));
        WritableImage both = draw(snapshot(floor, List.of(player, warning)));
        int x = (int) (Projection.x(p.x()) + Projection.TILE / 2);
        int y = (int) (Projection.feet(p.y()) - 8); // the parka
        assertEquals(alone.getPixelReader().getArgb(x, y), both.getPixelReader().getArgb(x, y));
        assertTrue(differs(alone, both, p), "the rest of the tile shows the warning");
    }

    /** A floor with one wall and, if {@code figure} is not null, one player. */
    private static GameSnapshot scene(Position wall, Position figure) {
        List<SpriteId> ground = new ArrayList<>(Collections.nCopies(14 * 10, SpriteId.FLOOR));
        ground.set(wall.y() * 14 + wall.x(), SpriteId.WALL);
        return snapshot(ground, figure == null ? List.of()
                : List.of(new EntityView(1, SpriteId.PLAYER, figure, Direction.DOWN, 4)));
    }

    private static GameSnapshot snapshot(List<SpriteId> ground, List<EntityView> entities) {
        return new GameSnapshot(1, GameState.PLAYING, Screen.GAME, 14, 10, ground, ground, entities, List.of(),
                Optional.empty(), 0, 300, "", List.of(), 0, List.of(), "", false);
    }

    @Test
    void theModeMenuAndCreativeDraw() throws Exception {
        session.handle(InputEvent.of('1'));
        save("8-mode-menu", draw(session.snapshot()));
        WritableImage hard = draw(playing('4'));
        WritableImage creative = draw(playing('1'));
        save("9-creative", creative);
        int timerRow = (int) (GuiRenderer.PAD + GuiRenderer.HUD_LINE / 2 - 4);
        int different = 0;
        for (int x = 0; x < (int) GuiRenderer.WIDTH; x++) {
            if (hard.getPixelReader().getArgb(x, timerRow) != creative.getPixelReader().getArgb(x, timerRow)) {
                different++;
            }
        }
        assertTrue(different > 40, "the timer row shows the mode and no time limit");
    }

    private static GameSnapshot playing(char mode) throws Exception {
        GameSession fresh = GameSession.fromConfig(Wiring.defaultModules(), GameConfig.load(GameConfig.DEFAULT_PATH));
        fresh.handle(InputEvent.of('1'));
        fresh.handle(InputEvent.of(mode));
        return fresh.snapshot();
    }

    @Test
    void mapTilesUseTheDesignColors() throws Exception {
        session.handle(InputEvent.of('1'));
        session.handle(InputEvent.of(InputEvent.Key.ENTER)); // Hard
        WritableImage image = draw(session.snapshot());
        // Top-left map tile is a wall: its raised top face is filled with {colors.wall}.
        int x = (int) (Projection.x(0) + Projection.TILE / 2);
        int y = (int) (Projection.y(0) - Projection.BLOCK + Projection.DEPTH / 2);
        assertColor(Palette.WALL, image.getPixelReader().getColor(x, y));
    }

    private static WritableImage draw(GameSnapshot snapshot) throws Exception {
        return onFxThread(canvas -> {
            new GuiRenderer().draw(canvas.getGraphicsContext2D(), snapshot, 0);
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
