
package nangorblast.world;

import nangorblast.core.DamageSource;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;
import nangorblast.core.TileReaction;

public class DestructibleBlock extends Block {

    public DestructibleBlock(Position position) {
        super(position);
    }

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
        deactivate();
        return new FloorTile();
    }
}
