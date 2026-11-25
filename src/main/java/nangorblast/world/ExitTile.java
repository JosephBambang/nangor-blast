package nangorblast.world;

import nangorblast.core.DamageSource;
import nangorblast.core.Entity;
import nangorblast.core.MoveEffect;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;
import nangorblast.core.TileReaction;

/**
 * The exit, {@code X} in the map file (F07.2). It is walkable like the floor; the engine checks
 * for a player on it in the end check (F09.4).
 */
public class ExitTile implements Tile {

    @Override
    public boolean isWalkable() {
        return true;
    }

    /** The exit does not block an explosion (F03.2 #14). */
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
        return SpriteId.EXIT;
    }
}
