package nangorblast.world;

import nangorblast.core.DamageSource;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.TileReaction;

/**
 * A block that nothing destroys (F04.2.1). It keeps the default {@code afterDestroyed()},
 * which returns the block itself.
 */
public class IndestructibleBlock extends Block {

    public IndestructibleBlock(Position position) {
        super(position);
    }

    /** Stops every explosion; the tile is not part of the explosion area (F04.2.1 #2, F03.2 #7). */
    @Override
    public TileReaction onExplosion(DamageSource source) {
        return TileReaction.STOP;
    }

    @Override
    public SpriteId sprite() {
        return SpriteId.WALL;
    }
}
