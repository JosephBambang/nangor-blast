package nangorblast.bomb;

import nangorblast.core.BombType;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;

/**
 * The strong bomb (F02.2.2): 4.5 s fuse, 2 tiles more range up to 7, breaks Reinforced Blocks,
 * and deals 2 damage to a vulnerable boss.
 */
public class PumpedBomb extends Bomb {

    /** F02.2.2 #3, #4, #5, #7. */
    public static final double FUSE_SECONDS = 4.5;
    public static final int EXTRA_RANGE = 2;
    public static final int MAX_RANGE = 7;
    public static final int BOSS_DAMAGE = 2;

    public PumpedBomb(PlayerAgent owner, Position position) {
        super(BombType.PUMPED, owner, position, FUSE_SECONDS, Math.min(MAX_RANGE, owner.blastRange() + EXTRA_RANGE));
    }

    @Override
    protected int bossDamage() {
        return BOSS_DAMAGE;
    }

    /** F02.2.2 #6. */
    @Override
    protected boolean breaksReinforced() {
        return true;
    }

    @Override
    public SpriteId sprite() {
        return SpriteId.BOMB_PUMPED;
    }
}
