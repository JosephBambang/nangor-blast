package nangorblast.world;

import nangorblast.core.DamageSource;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;
import nangorblast.core.TileReaction;

/**
 * A block that only a Pumped Bomb destroys (F04.2.3). The bomb decides through
 * {@link DamageSource#breaksReinforced()}, so this class never checks a bomb type.
 */
public class ReinforcedBlock extends Block {

    public ReinforcedBlock(Position position) {
        super(position);
    }

    /**
     * Stops every explosion; only a source that breaks Reinforced Blocks destroys it
     * (F04.2.3 #1, #2, F03.2 #10, #11).
     */
    @Override
    public TileReaction onExplosion(DamageSource source) {
        return source.breaksReinforced() ? TileReaction.DESTROY : TileReaction.STOP;
    }

    @Override
    public SpriteId sprite() {
        return SpriteId.REINFORCED;
    }

    @Override
    public Tile afterDestroyed() {
        return breakIntoFloor();
    }
}
