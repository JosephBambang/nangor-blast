package nangorblast.world;

import nangorblast.core.DamageSource;
import nangorblast.core.Entity;
import nangorblast.core.MoveEffect;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;
import nangorblast.core.TileReaction;

/** An empty walkable tile, {@code .} in the map file (F07.2); a destroyed block becomes one. */
public class FloorTile implements Tile {

    @Override
    public boolean isWalkable() {
        return true;
    }

    /** The explosion passes over the floor and keeps spreading (F03.2 #1). */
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
