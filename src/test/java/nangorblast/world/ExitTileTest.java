package nangorblast.world;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import nangorblast.core.TileReaction;
import nangorblast.core.MoveEffect;
import nangorblast.core.SpriteId;

class ExitTileTest {

    private final ExitTile tile = new ExitTile();

    @Test
    void exitShouldBeWalkable() {
        assertTrue(tile.isWalkable());
    }

    @Test
    void explosionShouldContinue() {
        assertEquals(TileReaction.CONTINUE, tile.onExplosion(null));
    }

    @Test
    void enteringExitShouldHaveNoSpecialEffect() {
        assertEquals(MoveEffect.NONE, tile.onEnter(null));
    }

    @Test
    void exitShouldHaveExitSprite() {
        assertEquals(SpriteId.EXIT, tile.sprite());
    }

    @Test
    void afterDestroyedShouldReturnSameTile() {
        assertSame(tile, tile.afterDestroyed());
    }
}
