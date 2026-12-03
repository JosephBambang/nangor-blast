package nangorblast.view.gui;

/**
 * Where the map is on the screen. The camera looks down at an angle (2.5D): a tile is wider than
 * deep, and a block rises above its tile, so it hides a little of what stands behind it. Columns
 * and rows stay horizontal and vertical, so the movement keys match the screen.
 */
final class Projection {

    /** Width and depth of a ground tile, and how high a block rises above it, in pixels. */
    static final double TILE = 48;
    static final double DEPTH = 44;
    static final double BLOCK = 18;
    /** The visible front of the ice slab under the map. */
    static final double SLAB = 16;
    /**
     * Where the feet of an entity are inside its tile, as a share of the depth. Far enough back that
     * the block in front of the tile hides at most the feet.
     */
    private static final double FEET = 0.55;
    /** From the center of an entity drawing down to its feet. */
    private static final double CENTER_TO_FEET = 17;

    private Projection() {
    }

    /** Left edge of a column; fractions are between two columns. */
    static double x(double col) {
        return GuiRenderer.PAD + col * TILE;
    }

    /** Back edge of a row on the ground. */
    static double y(double row) {
        return GuiRenderer.HUD_HEIGHT + BLOCK + row * DEPTH;
    }

    /** The ground line on which an entity in {@code row} stands. */
    static double feet(double row) {
        return y(row) + DEPTH * FEET;
    }

    /** Top edge of the 48 px square an entity in {@code row} is drawn in. */
    static double figureTop(double row) {
        return feet(row) - CENTER_TO_FEET - TILE / 2;
    }

    /**
     * The row whose blocks must be drawn before a figure at {@code row}. A figure between two
     * rows belongs to the front one, or the ground it walks onto would cover it.
     */
    static int depthRow(double row) {
        return (int) Math.ceil(row - 1e-6);
    }
}
