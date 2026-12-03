package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import nangorblast.core.Rules;

/** Where the 2.5D map is on the screen (B01). Needs no JavaFX toolkit. */
class ProjectionTest {

    @Test
    void columnsAndRowsStayHorizontalAndVertical() {
        assertEquals(Projection.TILE, Projection.x(4) - Projection.x(3));
        assertEquals(Projection.DEPTH, Projection.y(4) - Projection.y(3));
        assertEquals((Projection.x(3) + Projection.x(4)) / 2, Projection.x(3.5), 1e-9);
    }

    @Test
    void theMapFitsBetweenTheHudAndTheMessageLine() {
        assertTrue(Projection.y(0) - Projection.BLOCK >= GuiRenderer.HUD_HEIGHT, "top of the back wall");
        assertTrue(Projection.y(Rules.MAP_HEIGHT) + Projection.SLAB + GuiRenderer.HUD_LINE <= GuiRenderer.HEIGHT);
        assertTrue(Projection.x(Rules.MAP_WIDTH) <= GuiRenderer.WIDTH);
    }

    @Test
    void feetStayInsideTheTileAndAboveTheBlockInFront() {
        for (int row = 0; row < Rules.MAP_HEIGHT; row++) {
            double blockInFront = Projection.y(row + 1) - Projection.BLOCK;
            assertTrue(Projection.feet(row) > Projection.y(row));
            assertTrue(Projection.feet(row) < blockInFront, "a block in front never hides a whole figure");
        }
    }

    @Test
    void aFigureBetweenTwoRowsBelongsToTheFrontOne() {
        assertEquals(3, Projection.depthRow(3));
        assertEquals(4, Projection.depthRow(3.01));
        assertEquals(4, Projection.depthRow(3.99));
        assertEquals(4, Projection.depthRow(4 + 1e-9), "rounding errors at the end of a glide");
    }
}
