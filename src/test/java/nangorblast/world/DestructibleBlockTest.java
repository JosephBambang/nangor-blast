package nangorblast.world;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import nangorblast.core.Position;
import nangorblast.core.Tile;
import nangorblast.core.TileReaction;
import nangorblast.core.SpriteId;

class DestructibleBlockTest {

    private final DestructibleBlock block =
            new DestructibleBlock(new Position(2, 3));

    @Test
    void blockShouldNotBeWalkable() {
        assertFalse(block.isWalkable());
    }

    @Test
    void explosionShouldDestroyBlock() {
        assertEquals(TileReaction.DESTROY, block.onExplosion(null));
    }

    @Test
    void blockShouldHaveDestructibleSprite() {
        assertEquals(SpriteId.DESTRUCTIBLE, block.sprite());
    }

    @Test
    void destroyedBlockShouldBecomeFloor() {
        Tile replacement = block.afterDestroyed();

        assertNotSame(block, replacement);
        assertTrue(replacement.isWalkable());
        assertEquals(SpriteId.FLOOR, replacement.sprite());
        assertFalse(block.isActive());
    }

    @Test
    void blockShouldStayActiveUntilDestroyed() {
        block.onExplosion(null);

        assertTrue(block.isActive());
    }

    @Test
    void blockShouldStoreItsPosition() {
        assertEquals(new Position(2, 3), block.position());
    }
}
