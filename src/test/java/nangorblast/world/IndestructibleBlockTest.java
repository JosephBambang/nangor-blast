package nangorblast.world;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import nangorblast.core.Position;
import nangorblast.core.TileReaction;
import nangorblast.core.SpriteId;

class IndestructibleBlockTest {

    private final IndestructibleBlock block =
            new IndestructibleBlock(new Position(2, 3));

    @Test
    void blockShouldNotBeWalkable() {
        assertFalse(block.isWalkable());
    }

    @Test
    void explosionShouldStop() {
        assertEquals(TileReaction.STOP, block.onExplosion(null));
    }

    @Test
    void blockShouldHaveWallSprite() {
        assertEquals(SpriteId.WALL, block.sprite());
    }

    @Test
    void blockShouldRemainActiveAfterDestroyedAttempt() {
        assertTrue(block.isActive());
        assertSame(block, block.afterDestroyed());
        assertTrue(block.isActive());
    }

    @Test
    void blockShouldStoreItsPosition() {
        assertEquals(new Position(2, 3), block.position());
    }

    @Test
    void blockShouldInitiallyBeActive() {
        assertTrue(block.isActive());
    }
}
