package nangorblast.world;

import nangorblast.core.Tile;
import nangorblast.core.TileReaction;
import nangorblast.core.MoveEffect;
import nangorblast.core.DamageSource;
import nangorblast.core.Entity;
import nangorblast.core.SpriteId;

public class FloorTile implements Tile {

    @Override
    public boolean isWalkable() {
        return true;
    }

    @Override
    public TileReaction onExplosion(DamageSource source) {
        return TileReaction.CONTINUE;
    }

    @Override
    public MoveEffect onEnter(Entity entity) {
        return MoveEffect.NONE;
    }

    @Override
    public SpriteId sprite() {
        return SpriteId.FLOOR;
    }
}