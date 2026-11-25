package nangorblast.world;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;
import nangorblast.core.TileReaction;

class ReinforcedBlockTest {

    /** Normal and Remote Bomb explosions use the default rules. */
    private static final DamageSource NORMAL = DamageSource.of(DamageKind.EXPLOSION, 1);
    /** A Pumped Bomb explosion breaks Reinforced Blocks and deals 2 to a boss. */
    private static final DamageSource PUMPED =
            new DamageSource.Damage(DamageKind.EXPLOSION, 2, 2, true, 0);

    private final ReinforcedBlock block = new ReinforcedBlock(new Position(4, 1));

    @Test
    void blockShouldNotBeWalkable() {
        assertFalse(block.isWalkable());
    }

    @Test
    void normalExplosionShouldStopWithoutDestroying() {
        assertEquals(TileReaction.STOP, block.onExplosion(NORMAL));
        assertTrue(block.isActive());
    }

    @Test
    void pumpedExplosionShouldDestroyBlock() {
        assertEquals(TileReaction.DESTROY, block.onExplosion(PUMPED));
    }

    @Test
    void onExplosionShouldNotChangeState() {
        block.onExplosion(PUMPED);

        assertTrue(block.isActive());
    }

    @Test
    void destroyedBlockShouldBecomeFloorAndInactive() {
        Tile replacement = block.afterDestroyed();

        assertNotSame(block, replacement);
        assertTrue(replacement.isWalkable());
        assertEquals(SpriteId.FLOOR, replacement.sprite());
        assertFalse(block.isActive());
    }

    @Test
    void blockShouldHaveReinforcedSprite() {
        assertEquals(SpriteId.REINFORCED, block.sprite());
    }

    @Test
    void blockShouldStoreItsPosition() {
        assertEquals(new Position(4, 1), block.position());
    }
}
