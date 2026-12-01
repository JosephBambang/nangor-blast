package nangorblast.view.gui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;

import nangorblast.core.SpriteId;
import nangorblast.view.Palette;

/** Draws the ground: snow floor, stone bricks, crates, reinforced plates, ice, and the exit (DESIGN.md). */
final class TilePainter {

    private static final double T = GuiRenderer.TILE;
    private static final Color WALL = Color.web(Palette.WALL);
    private static final Color WOOD = Color.web(Palette.DESTRUCTIBLE);
    private static final Color STEEL = Color.web(Palette.REINFORCED);
    private static final Color ICE = Color.web(Palette.ICE);
    private static final Color EXIT = Color.web(Palette.EXIT);
    private static final Color FLOOR = Color.web(Palette.FLOOR);
    private static final Color LIGHT = Color.web(Palette.PLAYER);

    /** Draws one tile with its top-left corner at ({@code x}, {@code y}); {@code clock} moves the shine. */
    void paint(GraphicsContext g, SpriteId tile, int col, int row, double x, double y, double clock) {
        g.save();
        g.translate(x, y);
        switch (tile) {
            case WALL -> wall(g);
            case DESTRUCTIBLE -> crate(g, col, row);
            case REINFORCED -> plate(g);
            case ICE -> ice(g, col, row, clock);
            case EXIT -> exit(g, col, row, clock);
            default -> floor(g, col, row);
        }
        g.restore();
    }

    private void floor(GraphicsContext g, int col, int row) {
        g.setFill(FLOOR.deriveColor(0, 1, (col + row) % 2 == 0 ? 0.80 : 0.68, 1));
        g.fillRect(0, 0, T, T);
        // A few snow specks, in different places on every tile.
        g.setFill(LIGHT.deriveColor(0, 1, 1, 0.10));
        for (int i = 0; i < 3; i++) {
            g.fillOval(4 + scatter(col, row, i) * (T - 10), 4 + scatter(row, col, i + 7) * (T - 10), 3, 3);
        }
    }

    /** Always the same number between 0 and 1 for the same tile. */
    private static double scatter(int a, int b, int salt) {
        int h = a * 374761393 + b * 668265263 + salt * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0x7fffffff) / (double) Integer.MAX_VALUE;
    }

    private void wall(GraphicsContext g) {
        g.setFill(WALL);
        g.fillRect(0, 0, T, T);
        g.setFill(WALL.brighter());
        g.fillRect(0, 0, T, 3);
        g.setFill(WALL.deriveColor(0, 1, 0.62, 1));
        g.fillRect(0, T - 4, T, 4);
        g.setStroke(WALL.deriveColor(0, 1, 0.55, 1));
        g.setLineWidth(2);
        g.strokeLine(0, 16, T, 16);
        g.strokeLine(0, 31, T, 31);
        g.strokeLine(24, 3, 24, 16);
        g.strokeLine(12, 16, 12, 31);
        g.strokeLine(36, 16, 36, 31);
        g.strokeLine(24, 31, 24, T - 4);
    }

    private void crate(GraphicsContext g, int col, int row) {
        floor(g, col, row);
        shadow(g);
        g.setFill(WOOD);
        g.fillRoundRect(4, 4, T - 8, T - 8, 5, 5);
        g.setStroke(WOOD.deriveColor(0, 1, 0.72, 1));
        g.setLineWidth(1.5);
        for (int i = 1; i < 4; i++) {
            g.strokeLine(8, 4 + i * 10, T - 8, 4 + i * 10);
        }
        g.setStroke(WOOD.deriveColor(0, 1, 0.55, 1));
        g.setLineWidth(5);
        g.strokeLine(10, 10, T - 10, T - 10);
        g.strokeRoundRect(6.5, 6.5, T - 13, T - 13, 4, 4);
        g.setStroke(WOOD.deriveColor(0, 0.8, 1.35, 1));
        g.setLineWidth(1.5);
        g.strokeLine(6, 5, T - 6, 5);
    }

    private void plate(GraphicsContext g) {
        g.setFill(new LinearGradient(0, 0, T, T, false, CycleMethod.NO_CYCLE,
                new Stop(0, STEEL.brighter()), new Stop(0.5, STEEL), new Stop(1, STEEL.deriveColor(0, 1, 0.6, 1))));
        g.fillRoundRect(2, 2, T - 4, T - 4, 6, 6);
        g.setStroke(STEEL.deriveColor(0, 1, 0.45, 1));
        g.setLineWidth(2);
        g.strokeRoundRect(7, 7, T - 14, T - 14, 4, 4);
        g.strokeLine(7, T / 2, T - 7, T / 2);
        g.strokeLine(T / 2, 7, T / 2, T - 7);
        g.setFill(STEEL.deriveColor(0, 1, 0.4, 1));
        for (double dx : new double[] {11, T - 15}) {
            for (double dy : new double[] {11, T - 15}) {
                g.fillOval(dx, dy, 4, 4);
            }
        }
    }

    private void ice(GraphicsContext g, int col, int row, double clock) {
        g.setFill(new LinearGradient(0, 0, T, T, false, CycleMethod.NO_CYCLE,
                new Stop(0, ICE.interpolate(LIGHT, 0.45)), new Stop(0.6, ICE), new Stop(1, ICE.deriveColor(0, 1, 0.8, 1))));
        g.fillRect(0, 0, T, T);
        g.setStroke(LIGHT.deriveColor(0, 1, 1, 0.55));
        g.setLineWidth(1.5);
        g.strokePolyline(new double[] {8, 18, 22, 34}, new double[] {30, 26, 34, 30}, 4);
        g.strokePolyline(new double[] {28, 33, 40}, new double[] {10, 16, 14}, 3);
        // A stripe of light sweeps over the ice every three seconds.
        double sweep = (clock / 3 + scatter(col, row, 1) * 0.3) % 1;
        double at = -T + sweep * 3 * T;
        g.beginPath();
        g.rect(0, 0, T, T);
        g.clip();
        g.setFill(LIGHT.deriveColor(0, 1, 1, 0.28));
        g.fillPolygon(new double[] {at, at + 10, at + 10 - T / 2, at - T / 2}, new double[] {0, 0, T, T}, 4);
    }

    private void exit(GraphicsContext g, int col, int row, double clock) {
        floor(g, col, row);
        double pulse = 0.5 + 0.5 * Math.sin(clock * 3);
        g.setFill(EXIT.deriveColor(0, 1, 1, 0.14 + 0.14 * pulse));
        g.fillRoundRect(1, 1, T - 2, T - 2, 12, 12);
        // An arched doorway with a bright inside.
        g.setFill(EXIT.deriveColor(0, 1, 0.45, 1));
        g.fillRoundRect(9, 6, T - 18, T - 10, 24, 24);
        g.fillRect(9, T / 2, T - 18, T / 2 - 4);
        g.setFill(EXIT);
        g.fillRoundRect(14, 11, T - 28, T - 18, 18, 18);
        g.fillRect(14, T / 2, T - 28, T / 2 - 4);
        g.setFill(LIGHT.deriveColor(0, 1, 1, 0.55 + 0.35 * pulse));
        g.fillPolygon(new double[] {24, 32, 27, 27, 21, 21, 16}, new double[] {17, 26, 26, 37, 37, 26, 26}, 7);
    }

    private static void shadow(GraphicsContext g) {
        g.setFill(Color.color(0, 0, 0, 0.35));
        g.fillRoundRect(6, 7, T - 8, T - 8, 6, 6);
    }
}
