package nangorblast.world;

import nangorblast.core.DamageSource;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;
import nangorblast.core.TileReaction;

/**
 * A block that any explosion destroys (F04.2.2). What it drops, including the hidden power-up of
 * F04.2.2 #3, is decided by {@link PowerUpDropSystem} when it breaks.
 */
public class DestructibleBlock extends Block {

    public DestructibleBlock(Position position) {
        super(position);
    }

    /** Any explosion destroys the block and stops on it (F04.2.2 #2, F03.2 #8). */
    @Override
    public TileReaction onExplosion(DamageSource source) {
        return TileReaction.DESTROY;
    }

    @Override
    public SpriteId sprite() {
        return SpriteId.DESTRUCTIBLE;
    }

    @Override
    public Tile afterDestroyed() {
        return breakIntoFloor();
    }
}
