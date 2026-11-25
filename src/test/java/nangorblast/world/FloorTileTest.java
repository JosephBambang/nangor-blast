package nangorblast.world;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import nangorblast.core.TileReaction;
import nangorblast.core.MoveEffect;
import nangorblast.core.SpriteId;

class FloorTileTest {

    private final FloorTile tile = new FloorTile();

    @Test
    void floorShouldBeWalkable() {
        assertTrue(tile.isWalkable());
    }

    @Test
    void explosionShouldContinue() {
        assertEquals(TileReaction.CONTINUE, tile.onExplosion(null));
    }

    @Test
    void enteringFloorShouldHaveNoSpecialEffect() {
        assertEquals(MoveEffect.NONE, tile.onEnter(null));
    }

    @Test
    void floorShouldHaveFloorSprite() {
        assertEquals(SpriteId.FLOOR, tile.sprite());
    }

    @Test
    void afterDestroyedShouldReturnSameTile() {
        assertSame(tile, tile.afterDestroyed());
    }
}
