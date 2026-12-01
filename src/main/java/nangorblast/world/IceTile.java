package nangorblast.world;

import nangorblast.core.DamageSource;
import nangorblast.core.Entity;
import nangorblast.core.MoveEffect;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;
import nangorblast.core.TileReaction;

/**
 * Slippery ground, {@code I} in the map file (F07.3.4). It only reports that a visitor keeps
 * sliding; the player acts on it, while enemies and bombs ignore it (F07.3.4 #1, #5 and PRD
 * pending #3).
 */
public class IceTile implements Tile {

    @Override
    public boolean isWalkable() {
        return true;
    }

    /** Ice does not block an explosion (F03.2 #13). */
    @Override
    public TileReaction onExplosion(DamageSource source) {
        return TileReaction.CONTINUE;
    }

    /** The visitor keeps moving in its last direction (F07.3.4 #2). */
    @Override
    public MoveEffect onEnter(Entity entity) {
        return MoveEffect.SLIDE;
    }

    @Override
    public SpriteId sprite() {
        return SpriteId.ICE;
    }
}
