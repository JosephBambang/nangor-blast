package nangorblast.view.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import nangorblast.core.Direction;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.EntityView;
import nangorblast.core.GameSnapshot.Screen;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.view.HudText;
import nangorblast.view.Palette;

/**
 * Draws a {@link GameSnapshot} on a JavaFX canvas in 2.5D with the DESIGN.md colors: the map
 * through {@link Projection}, drawn shapes in place of the CLI glyphs, and smooth movement from
 * {@link Animator}. Runs on the JavaFX application thread.
 */
final class GuiRenderer {

    static final double PAD = 16;
    static final double HUD_LINE = 22;
    static final int MAP_COLUMNS = 14;
    static final int MAP_ROWS = 10;
    static final double WIDTH = MAP_COLUMNS * Projection.TILE + 2 * PAD;
    static final double HUD_HEIGHT = 4 * HUD_LINE + PAD;
    static final double HEIGHT = HUD_HEIGHT + Projection.BLOCK + MAP_ROWS * Projection.DEPTH + Projection.SLAB
            + 2 * PAD + HUD_LINE;

    private static final Font HUD_FONT = Font.font("Monospaced", FontWeight.BOLD, 16);
    private static final Font TITLE_FONT = Font.font("Monospaced", FontWeight.BOLD, 36);
    private static final Font SUBTITLE_FONT = Font.font("Monospaced", FontWeight.BOLD, 24);
    private static final int SNOWFLAKES = 70;
    private static final double REFLECTION_ALPHA = 0.2;
    private static final double REFLECTION_SCALE = 0.55;

    private final Animator animator = new Animator();
    private final TilePainter tiles = new TilePainter();
    private final EntityPainter entities = new EntityPainter();
    private final HudPainter hud = new HudPainter(entities);

    /** Draws one frame; {@code now} is the time of the frame in seconds. */
    void draw(GraphicsContext g, GameSnapshot s, double now) {
        animator.update(s, now);
        g.setFill(color(Palette.BACKGROUND));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setTextBaseline(VPos.CENTER);
        switch (s.screen()) {
            case MAIN_MENU -> drawMainMenu(g, s, now);
            case HOW_TO_PLAY -> drawHowToPlay(g, s, now);
            case GAME, PAUSE, GAME_OVER, MAP_EDITOR -> drawGame(g, s);
        }
    }

    /** Night sky, mountains, and falling snow behind the menu screens. */
    private void drawBackdrop(GraphicsContext g, double now) {
        g.setFill(new LinearGradient(0, 0, 0, HEIGHT, false, CycleMethod.NO_CYCLE,
                new Stop(0, color(Palette.BACKGROUND)), new Stop(1, color(Palette.FLOOR).brighter())));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        mountain(g, 120, 330, 190, 0.55);
        mountain(g, 560, 380, 250, 0.5);
        mountain(g, 350, 300, 150, 0.75);
        g.setFill(color(Palette.PLAYER).deriveColor(0, 1, 1, 0.5));
        for (int i = 0; i < SNOWFLAKES; i++) {
            double size = 1.5 + i % 3;
            double x = (i * 97.3 + Math.sin(now * 0.6 + i) * 14) % WIDTH;
            double y = (i * 53.7 + now * (18 + 9 * (i % 4))) % HEIGHT;
            g.fillOval(x, y, size, size);
        }
    }

    private void mountain(GraphicsContext g, double peak, double halfWidth, double height, double shade) {
        double top = HEIGHT - height;
        g.setFill(color(Palette.WALL).deriveColor(0, 1, shade * 0.7, 1));
        g.fillPolygon(new double[] {peak - halfWidth, peak, peak + halfWidth}, new double[] {HEIGHT, top, HEIGHT}, 3);
        g.setFill(color(Palette.ICE).deriveColor(0, 0.5, shade, 0.8));
        double cap = height * 0.22;
        double side = halfWidth * 0.22;
        g.fillPolygon(new double[] {peak - side, peak, peak + side, peak + side / 3, peak, peak - side / 2},
                new double[] {top + cap, top, top + cap, top + cap * 0.75, top + cap * 1.2, top + cap * 0.75}, 6);
    }

    private void drawMainMenu(GraphicsContext g, GameSnapshot s, double now) {
        drawBackdrop(g, now);
        double y = HEIGHT / 2 - 190;
        double hop = -Math.abs(Math.sin(now * 3)) * 5;
        showcase(g, SpriteId.PLAYER, WIDTH / 2 - 220, y - 24 + hop, now);
        showcase(g, SpriteId.BOSS, WIDTH / 2 + 172, y - 24, now);
        showcase(g, SpriteId.BOMB_NORMAL, WIDTH / 2 - 24, y - 100, now);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFont(TITLE_FONT);
        g.setFill(color(Palette.BACKGROUND));
        g.fillText("NANGOR BLAST", WIDTH / 2 + 3, y + 3);
        g.setFill(color(Palette.ICE));
        g.fillText("NANGOR BLAST", WIDTH / 2, y);
        g.setFont(HUD_FONT);
        g.setFill(color(Palette.HUD_MUTED));
        double lineY = y + 44;
        for (String line : s.lines()) { // the tagline, or the modes in the mode menu (BXX)
            g.fillText(line, WIDTH / 2, lineY);
            lineY += HUD_LINE;
        }
        double extra = (s.lines().size() - 1) * HUD_LINE;
        y += extra;
        drawOptions(g, s, y + 110);
        g.setFill(color(Palette.HUD_MUTED));
        g.fillText("Press 1-" + s.menuOptions().size() + ", or use Up/Down and Enter", WIDTH / 2,
                y + 130 + s.menuOptions().size() * 40);
        drawMessage(g, s, y + 165 + s.menuOptions().size() * 40);
    }

    private void showcase(GraphicsContext g, SpriteId sprite, double x, double y, double now) {
        entities.paint(g, sprite, x, y, new EntityPainter.Pose(Direction.DOWN, false, now, now, 0));
    }

    private void drawHowToPlay(GraphicsContext g, GameSnapshot s, double now) {
        drawBackdrop(g, now);
        panel(g, PAD / 2, PAD / 2, WIDTH - PAD, HEIGHT - PAD);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFont(SUBTITLE_FONT);
        g.setFill(color(Palette.ICE));
        g.fillText(s.menuTitle(), WIDTH / 2, PAD + 24);
        g.setTextAlign(TextAlignment.LEFT);
        g.setFont(HUD_FONT);
        g.setFill(color(Palette.HUD_TEXT));
        double y = PAD + 70;
        for (String line : s.lines()) {
            g.fillText(line, PAD + 8, y);
            y += HUD_LINE;
        }
        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(color(Palette.HUD_MUTED));
        g.fillText("Press Enter or Esc to return to the menu", WIDTH / 2, y + HUD_LINE);
        drawMessage(g, s, y + 2 * HUD_LINE + 8);
    }

    private void drawGame(GraphicsContext g, GameSnapshot s) {
        if (s.screen() == Screen.MAP_EDITOR) {
            drawEditorHeader(g, s);
        } else {
            hud.paint(g, s);
        }
        drawMap(g, s);

        double messageY = Projection.y(s.height()) + Projection.SLAB + PAD + HUD_LINE / 2;
        g.setTextAlign(TextAlignment.LEFT);
        g.setFont(HUD_FONT);
        g.setFill(color(s.messageIsError() ? Palette.DANGER : Palette.HUD_MUTED));
        g.fillText(s.message().isEmpty() ? HudText.hint(s) : s.message(), PAD, messageY);

        if (s.screen() == Screen.MAP_EDITOR) {
            drawCursor(g, s);
        } else if (s.screen() != Screen.GAME) {
            drawOverlay(g, s);
        }
    }

    private void drawEditorHeader(GraphicsContext g, GameSnapshot s) {
        g.setTextAlign(TextAlignment.LEFT);
        g.setFont(HUD_FONT);
        g.setFill(color(Palette.HUD_TEXT));
        double y = PAD + HUD_LINE / 2 - 5;
        for (String line : s.lines()) {
            g.fillText(line, PAD, y);
            y += HUD_LINE;
        }
    }

    /**
     * The map from back to front, so that whatever is nearer to the camera covers what is behind
     * it: the flat ground, shadows and everything painted on the ground, and then row by row the
     * blocks of the row and the figures that stand in it.
     */
    private void drawMap(GraphicsContext g, GameSnapshot s) {
        double clock = animator.clock();
        List<EntityView> views = views(s);
        eachTile(s, (tile, col, row) -> tiles.ground(g, tile, col, row, clock));
        tiles.slab(g, s.width(), s.height());
        eachTile(s, (tile, col, row) -> {
            if (TilePainter.isBlock(tile)) {
                tiles.blockShadow(g, col, row, col == s.width() - 1);
            }
        });
        for (EntityView e : views) {
            entities.paintGround(g, e.sprite(), Projection.x(e.position().x()), Projection.y(e.position().y()), pose(e));
        }
        views.sort(Comparator.comparingDouble(animator::y)); // stable: keeps the drawing order within a row
        for (int row = 0; row < s.height(); row++) {
            for (int col = 0; col < s.width(); col++) {
                SpriteId tile = groundAt(s, col, row);
                tiles.block(g, tile, col, row);
                if (tile == SpriteId.EXIT) {
                    tiles.exitBeam(g, col, row, clock);
                }
            }
            for (EntityView e : views) {
                if (Projection.depthRow(animator.y(e)) == row) {
                    drawFigure(g, s, e);
                }
            }
        }
    }

    private void drawFigure(GraphicsContext g, GameSnapshot s, EntityView e) {
        double x = Projection.x(animator.x(e));
        double y = Projection.figureTop(animator.y(e));
        EntityPainter.Pose pose = pose(e);
        int col = (int) Math.round(animator.x(e));
        int row = (int) Math.round(animator.y(e));
        if (e.sprite().layer() < SpriteId.EXPLOSION.layer() && groundAt(s, col, row) == SpriteId.ICE) {
            drawReflection(g, e.sprite(), x, y, col, row, pose);
        }
        entities.paint(g, e.sprite(), x, y, pose);
    }

    /** A faint upside-down copy on the ice. */
    private void drawReflection(GraphicsContext g, SpriteId sprite, double x, double y, int col, int row,
                                EntityPainter.Pose pose) {
        double feet = Projection.feet(row);
        g.save();
        g.beginPath();
        g.rect(Projection.x(col), Projection.y(row), Projection.TILE, Projection.DEPTH);
        g.clip();
        g.setGlobalAlpha(REFLECTION_ALPHA);
        g.translate(0, feet * (1 + REFLECTION_SCALE));
        g.scale(1, -REFLECTION_SCALE);
        entities.paint(g, sprite, x, y, pose);
        g.restore();
    }

    private EntityPainter.Pose pose(EntityView e) {
        return new EntityPainter.Pose(e.direction(), animator.isMoving(e), animator.clock(), animator.age(e),
                animator.height(e));
    }

    /** What to draw on the map. Snapshots without entities, such as a draft, show the top sprites. */
    private static List<EntityView> views(GameSnapshot s) {
        List<EntityView> views = new ArrayList<>();
        Set<Position> burning = new HashSet<>();
        for (EntityView e : s.entities()) {
            // The explosion and its marker share the center tile; one fire is enough.
            if (e.sprite() != SpriteId.EXPLOSION || burning.add(e.position())) {
                views.add(e);
            }
        }
        if (s.tiles().isEmpty()) {
            for (int i = 0; i < s.cells().size(); i++) {
                if (s.cells().get(i).layer() > 0) {
                    Position p = new Position(i % s.width(), i / s.width());
                    views.add(new EntityView(-1 - i, s.cells().get(i), p, Direction.DOWN, 0));
                }
            }
        }
        return views;
    }

    private static SpriteId groundAt(GameSnapshot s, int col, int row) {
        if (!s.tiles().isEmpty()) {
            return s.tiles().get(row * s.width() + col);
        }
        SpriteId top = s.cell(col, row);
        return top.layer() == 0 ? top : SpriteId.FLOOR;
    }

    @FunctionalInterface
    private interface TileAction {
        void accept(SpriteId tile, int col, int row);
    }

    private static void eachTile(GameSnapshot s, TileAction action) {
        for (int row = 0; row < s.height(); row++) {
            for (int col = 0; col < s.width(); col++) {
                action.accept(groundAt(s, col, row), col, row);
            }
        }
    }

    /** DESIGN.md editor-cursor: a frame around the highlighted tile, as high as the block on it. */
    private void drawCursor(GraphicsContext g, GameSnapshot s) {
        int col = s.selectedOption() % s.width();
        int row = s.selectedOption() / s.width();
        double x = Projection.x(col);
        double lift = TilePainter.isBlock(groundAt(s, col, row)) ? Projection.BLOCK : 0;
        double y = Projection.y(row) - lift;
        g.setStroke(color(Palette.HUD_TEXT));
        g.setLineWidth(3);
        g.strokeRect(x + 1.5, y + 1.5, Projection.TILE - 3, Projection.DEPTH + lift - 3);
        if (lift > 0) {
            g.strokeLine(x + 1.5, y + Projection.DEPTH, x + Projection.TILE - 1.5, y + Projection.DEPTH);
        }
    }

    private void panel(GraphicsContext g, double x, double y, double w, double h) {
        g.setFill(color(Palette.BACKGROUND).deriveColor(0, 1, 1, 0.9));
        g.fillRoundRect(x, y, w, h, 14, 14);
        g.setStroke(color(Palette.WALL));
        g.setLineWidth(2);
        g.strokeRoundRect(x, y, w, h, 14, 14);
    }

    private void drawOverlay(GraphicsContext g, GameSnapshot s) {
        double w = 380;
        double h = 90 + s.lines().size() * HUD_LINE + s.menuOptions().size() * 40;
        double x = (WIDTH - w) / 2;
        double top = HUD_HEIGHT;
        double mapHeight = Projection.y(s.height()) - top;
        double y = top + (mapHeight - h) / 2;
        g.setFill(color(Palette.BACKGROUND).deriveColor(0, 1, 1, 0.55)); // dims the frozen game
        g.fillRect(PAD, top, s.width() * Projection.TILE, mapHeight);
        panel(g, x, y, w, h);

        g.setTextAlign(TextAlignment.CENTER);
        g.setFont(SUBTITLE_FONT);
        g.setFill(color(s.state() == GameState.LOSE ? Palette.DANGER : Palette.ICE));
        g.fillText(s.menuTitle(), WIDTH / 2, y + 32);
        g.setFont(HUD_FONT);
        g.setFill(color(Palette.HUD_TEXT));
        double ty = y + 66;
        for (String line : s.lines()) {
            g.fillText(line, WIDTH / 2, ty);
            ty += HUD_LINE;
        }
        drawOptions(g, s, ty + 14);
    }

    private void drawOptions(GraphicsContext g, GameSnapshot s, double y) {
        g.setFont(HUD_FONT);
        g.setTextAlign(TextAlignment.CENTER);
        for (int i = 0; i < s.menuOptions().size(); i++) {
            String label = (i + 1) + ". " + s.menuOptions().get(i);
            double rowY = y + i * 40;
            if (i == s.selectedOption()) {
                g.setFill(color(Palette.HUD_TEXT));
                g.fillRoundRect(WIDTH / 2 - 120, rowY - 16, 240, 32, 10, 10);
                g.setFill(color(Palette.BACKGROUND));
            } else {
                g.setFill(color(Palette.HUD_MUTED));
            }
            g.fillText(label, WIDTH / 2, rowY);
        }
    }

    private void drawMessage(GraphicsContext g, GameSnapshot s, double y) {
        if (!s.message().isEmpty()) {
            g.setTextAlign(TextAlignment.CENTER);
            g.setFont(HUD_FONT);
            g.setFill(color(s.messageIsError() ? Palette.DANGER : Palette.HUD_MUTED));
            g.fillText(s.message(), WIDTH / 2, y);
        }
    }

    private static Color color(String hex) {
        return Color.web(hex);
    }
}
