package nangorblast.world;

import nangorblast.core.Position;
import nangorblast.core.Tile;
import nangorblast.core.TileReaction;
import nangorblast.core.DamageSource;
import nangorblast.core.SpriteId;

public class IndestructibleBlock extends Block {

    public IndestructibleBlock(Position position) {
        super(position);
    }

    @Override
    public TileReaction onExplosion(DamageSource source) {
        return TileReaction.STOP;
    }

    @Override
    public SpriteId sprite() {
        return SpriteId.WALL;
    }

    @Override
    public Tile afterDestroyed() {
        return this;
    }
}