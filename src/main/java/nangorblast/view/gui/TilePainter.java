package nangorblast.view.gui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;

import nangorblast.core.SpriteId;
import nangorblast.view.Palette;

/**
 * Draws the ground and the blocks in 2.5D (DESIGN.md): flat snow, ice, and exit, and walls,
 * crates, and plates with a top and a front face. Everything that does not move comes from an
 * {@link ImageCache}; snow and icicles differ between a few variants.
 */
final class TilePainter {

    private static final double T = Projection.TILE;
    private static final double D = Projection.DEPTH;
    private static final double H = Projection.BLOCK;
    private static final Color WALL = Color.web(Palette.WALL);
    private static final Color WOOD = Color.web(Palette.DESTRUCTIBLE);
    private static final Color STEEL = Color.web(Palette.REINFORCED);
    private static final Color ICE = Color.web(Palette.ICE);
    private static final Color EXIT = Color.web(Palette.EXIT);
    private static final Color FLOOR = Color.web(Palette.FLOOR);
    private static final Color LIGHT = Color.web(Palette.PLAYER);
    private static final Color SNOW = LIGHT.interpolate(ICE, 0.2);

    /** How many different versions of a floor tile or a wall exist. */
    private static final int VARIANTS = 8;
    /** Room below a block picture for the parts that hang over its front. */
    private static final double MARGIN = 4;

    private final ImageCache images = new ImageCache();

    private static int variant(int col, int row) {
        return (int) (scatter(col, row, 20) * (VARIANTS - 1) + 0.5);
    }

    private static final Color SHADE = Color.color(0, 0, 0, 0.42);
    private static final Color SHINE = LIGHT.deriveColor(0, 1, 1, 0.28);
    private static final double SHADOW_RIGHT = 16;
    private static final double SHADOW_FRONT = 10;
    private static final double SLAB_ICICLES = 10;

    static boolean isBlock(SpriteId tile) {
        return tile == SpriteId.WALL || tile == SpriteId.DESTRUCTIBLE || tile == SpriteId.REINFORCED;
    }

    // ---- ground ---------------------------------------------------------------------------

    /** The flat part of a tile; under a block it is plain floor. {@code clock} moves the shine. */
    void ground(GraphicsContext g, SpriteId tile, int col, int row, double clock) {
        g.save();
        g.translate(Projection.x(col), Projection.y(row));
        int shade = (col + row) % 2;
        int variant = variant(col, row);
        switch (tile) {
            case ICE -> {
                images.draw(g, "ice", 0, 0, 0, T, D, this::ice);
                iceShine(g, col, row, clock);
            }
            case EXIT -> {
                images.draw(g, "floor" + shade, variant, 0, 0, T, D, c -> floor(c, shade, variant));
                exit(g, clock);
            }
            default -> images.draw(g, "floor" + shade, variant, 0, 0, T, D, c -> floor(c, shade, variant));
        }
        g.restore();
    }

    private void floor(GraphicsContext g, int shade, int variant) {
        g.setFill(FLOOR.deriveColor(0, 1, shade == 0 ? 1.0 : 0.86, 1));
        g.fillRect(0, 0, T, D);
        // Snow specks, in different places on every tile.
        for (int i = 0; i < 4; i++) {
            g.setFill(SNOW.deriveColor(0, 1, 1, 0.05 + 0.04 * (i % 2)));
            g.fillOval(3 + scatter(variant, shade, i) * (T - 14), 3 + scatter(shade, variant, i + 7) * (D - 8),
                    8 - 2 * (i % 2), 3);
        }
    }

    /** Always the same number between 0 and 1 for the same tile. */
    private static double scatter(int a, int b, int salt) {
        int h = a * 374761393 + b * 668265263 + salt * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0x7fffffff) / (double) Integer.MAX_VALUE;
    }

    /** A frozen pool: a little lower than the snow, with cracks. */
    private void ice(GraphicsContext g) {
        g.setFill(new LinearGradient(0, 0, 0, D, false, CycleMethod.NO_CYCLE,
                new Stop(0, ICE.deriveColor(0, 1, 0.72, 1)), new Stop(0.25, ICE), new Stop(1, ICE.interpolate(LIGHT, 0.4))));
        g.fillRect(0, 0, T, D);
        g.setFill(ICE.deriveColor(0, 1, 0.5, 1));
        g.fillRect(0, 0, T, 3);
        g.setStroke(LIGHT.deriveColor(0, 1, 1, 0.6));
        g.setLineWidth(1.4);
        g.strokePolyline(new double[] {8, 18, 22, 34}, new double[] {28, 25, 31, 28}, 4);
        g.strokePolyline(new double[] {28, 33, 40}, new double[] {11, 16, 14}, 3);
    }

    /** A band of light that moves over the ice every three seconds. */
    private void iceShine(GraphicsContext g, int col, int row, double clock) {
        double sweep = (clock / 3 + scatter(col, row, 1) * 0.3) % 1;
        double left = sweep * 3 * T - T;
        double from = Math.max(0, left);
        double to = Math.min(T, left + 12);
        if (to > from) {
            g.setFill(SHINE);
            g.fillRect(from, 3, to - from, D - 3);
        }
    }

    /** A glowing ring on the ground; its light is drawn by {@link #exitBeam}. */
    private void exit(GraphicsContext g, double clock) {
        double pulse = 0.5 + 0.5 * Math.sin(clock * 3);
        g.setFill(EXIT.deriveColor(0, 1, 1, 0.22 + 0.12 * pulse));
        g.fillOval(1, 2, T - 2, D - 4);
        g.setStroke(EXIT);
        g.setLineWidth(3);
        g.strokeOval(5, 6, T - 10, D - 12);
        g.setFill(LIGHT.deriveColor(0, 1, 1, 0.75));
        g.fillPolygon(new double[] {24, 33, 28, 28, 20, 20, 15}, new double[] {11, 21, 21, 33, 33, 21, 21}, 7);
    }

    /** The pillar of light over the exit. It lets everything behind it shine through. */
    void exitBeam(GraphicsContext g, int col, int row, double clock) {
        double x = Projection.x(col);
        double base = Projection.y(row) + D - 8;
        double height = 46 + 3 * Math.sin(clock * 3);
        g.setFill(new LinearGradient(0, base, 0, base - height, false, CycleMethod.NO_CYCLE,
                new Stop(0, EXIT.deriveColor(0, 1, 1, 0.45)), new Stop(1, EXIT.deriveColor(0, 1, 1, 0))));
        g.fillRect(x + 7, base - height, T - 14, height);
        g.setFill(LIGHT.deriveColor(0, 1, 1, 0.7));
        for (int i = 0; i < 4; i++) { // sparks that rise and start again
            double rise = (clock * 0.5 + i * 0.27) % 1;
            g.fillOval(x + 12 + i * 7, base - rise * height, 2.5, 2.5);
        }
    }

    // ---- blocks ---------------------------------------------------------------------------

    /** The shadow a block throws on the ground in front of it and, inside the map, to its right. */
    void blockShadow(GraphicsContext g, int col, int row, boolean rightEdge) {
        double x = Projection.x(col);
        double y = Projection.y(row);
        if (!rightEdge) {
            images.draw(g, "shadow-right", 0, x + T, y, SHADOW_RIGHT, D, c -> {
                c.setFill(new LinearGradient(0, 0, SHADOW_RIGHT, 0, false, CycleMethod.NO_CYCLE,
                        new Stop(0, SHADE), new Stop(1, Color.TRANSPARENT)));
                c.fillRect(0, 0, SHADOW_RIGHT, D);
            });
        }
        images.draw(g, "shadow-front", 0, x, y + D, T, SHADOW_FRONT, c -> {
            c.setFill(new LinearGradient(0, 0, 0, SHADOW_FRONT, false, CycleMethod.NO_CYCLE,
                    new Stop(0, SHADE), new Stop(1, Color.TRANSPARENT)));
            c.fillRect(0, 0, T, SHADOW_FRONT);
        });
    }

    /** A block with its top face raised and its front face below it. */
    void block(GraphicsContext g, SpriteId tile, int col, int row) {
        double x = Projection.x(col);
        double y = Projection.y(row) - H;
        double height = D + H + MARGIN;
        switch (tile) {
            case WALL -> {
                int variant = variant(col, row);
                images.draw(g, "wall", variant, x, y, T, height, c -> wall(c, variant));
            }
            case DESTRUCTIBLE -> images.draw(g, "crate", 0, x, y, T, height, this::crate);
            case REINFORCED -> images.draw(g, "plate", 0, x, y, T, height, this::plate);
            default -> {
                // Only blocks have a height.
            }
        }
    }

    private static LinearGradient front(Color color, double top, double bottom) {
        return new LinearGradient(0, top, 0, bottom, false, CycleMethod.NO_CYCLE,
                new Stop(0, color.deriveColor(0, 1, 0.74, 1)), new Stop(1, color.deriveColor(0, 1, 0.42, 1)));
    }

    /** Stone with snow on its edges and icicles on its front. */
    private void wall(GraphicsContext g, int variant) {
        g.setFill(front(WALL, D, D + H));
        g.fillRect(0, D, T, H);
        g.setStroke(WALL.deriveColor(0, 1, 0.35, 1));
        g.setLineWidth(1.5);
        g.strokeLine(0, D + H / 2, T, D + H / 2);
        g.strokeLine(16, D, 16, D + H / 2);
        g.strokeLine(36, D, 36, D + H / 2);
        g.strokeLine(26, D + H / 2, 26, D + H);

        g.setFill(WALL);
        g.fillRect(0, 0, T, D);
        g.setStroke(WALL.deriveColor(0, 1, 0.82, 1));
        g.setLineWidth(1.2);
        g.strokeRect(0.5, 0.5, T - 1, D - 1);
        g.setFill(SNOW.deriveColor(0, 1, 1, 0.9));
        g.fillOval(2 + scatter(variant, 0, 2) * 8, 2, 20, 6);
        g.fillOval(T - 20 - scatter(variant, 0, 3) * 6, 3, 16, 5);
        g.fillRoundRect(0, D - 4, T, 5, 4, 4);
        for (int i = 0; i < 4; i++) {
            double x = 1 + i * 12 + scatter(variant, 0, i + 11) * 5;
            double length = 4 + scatter(0, variant, i + 5) * 7;
            g.fillPolygon(new double[] {x, x + 5, x + 2.5}, new double[] {D, D, D + length}, 3);
        }
    }

    private void crate(GraphicsContext g) {
        double in = 3;
        double top = 3;
        g.setFill(front(WOOD, D, D + H));
        g.fillRect(in, D - 2, T - 2 * in, H - 1);
        g.setStroke(WOOD.deriveColor(0, 1, 0.38, 1));
        g.setLineWidth(3);
        g.strokeRect(in + 1.5, D, T - 2 * in - 3, H - 4);
        g.strokeLine(in + 3, D + 1, T - in - 3, D + H - 5);

        g.setFill(WOOD);
        g.fillRoundRect(in, top, T - 2 * in, D - top - 2, 3, 3);
        g.setStroke(WOOD.deriveColor(0, 1, 0.75, 1));
        g.setLineWidth(1.5);
        for (int i = 1; i < 4; i++) {
            g.strokeLine(in + 4, top + i * 10, T - in - 4, top + i * 10);
        }
        g.setStroke(WOOD.deriveColor(0, 1, 0.6, 1));
        g.setLineWidth(4);
        g.strokeLine(in + 6, top + 6, T - in - 6, D - 8);
        g.strokeRoundRect(in + 2, top + 2, T - 2 * in - 4, D - top - 6, 3, 3);
        g.setStroke(WOOD.deriveColor(0, 0.8, 1.4, 1));
        g.setLineWidth(1.5);
        g.strokeLine(in + 1, top + 1, T - in - 1, top + 1);
    }

    private void plate(GraphicsContext g) {
        double in = 1;
        g.setFill(front(STEEL, D, D + H));
        g.fillRect(in, D - 1, T - 2 * in, H);
        g.setFill(STEEL.deriveColor(0, 1, 0.35, 1));
        for (double x : new double[] {8, T / 2 - 2, T - 12}) {
            g.fillOval(x, D + H / 2 - 2, 4, 4);
        }
        g.setFill(new LinearGradient(0, 0, T, D, false, CycleMethod.NO_CYCLE,
                new Stop(0, STEEL.brighter()), new Stop(0.5, STEEL), new Stop(1, STEEL.deriveColor(0, 1, 0.75, 1))));
        g.fillRoundRect(in, 1, T - 2 * in, D - 1, 5, 5);
        g.setStroke(STEEL.deriveColor(0, 1, 0.5, 1));
        g.setLineWidth(2);
        g.strokeRoundRect(7, 7, T - 14, D - 13, 4, 4);
        g.strokeLine(7, D / 2, T - 7, D / 2);
        g.strokeLine(T / 2, 7, T / 2, D - 6);
        g.setFill(STEEL.deriveColor(0, 1, 0.4, 1));
        for (double dx : new double[] {11, T - 15}) {
            for (double dy : new double[] {11, D - 14}) {
                g.fillOval(dx, dy, 4, 4);
            }
        }
    }

    /** The front of the ice slab that carries the map. */
    void slab(GraphicsContext g, int width, int height) {
        double w = width * T;
        images.draw(g, "slab", width, Projection.x(0), Projection.y(height), w, Projection.SLAB + SLAB_ICICLES,
                c -> slab(c, width));
    }

    private void slab(GraphicsContext g, int width) {
        double w = width * T;
        g.setFill(new LinearGradient(0, 0, 0, Projection.SLAB, false, CycleMethod.NO_CYCLE,
                new Stop(0, ICE.deriveColor(0, 1, 0.5, 1)), new Stop(1, ICE.deriveColor(0, 1, 0.2, 1))));
        g.fillRect(0, 0, w, Projection.SLAB - 4);
        for (int i = 0; i < width * 3; i++) {
            double left = i * T / 3;
            double length = 3 + scatter(i, 3, 4) * 8;
            g.fillPolygon(new double[] {left, left + T / 3, left + T / 6},
                    new double[] {Projection.SLAB - 4, Projection.SLAB - 4, Projection.SLAB - 4 + length}, 3);
        }
        g.setStroke(SNOW.deriveColor(0, 1, 1, 0.5));
        g.setLineWidth(1.5);
        g.strokeLine(0, 0.75, w, 0.75);
    }
}
