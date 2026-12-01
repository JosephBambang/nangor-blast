package nangorblast.bomb;

import nangorblast.core.BombType;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;

/** The default bomb (F02.2.1): 3 s fuse and the owner's blast range. */
public class NormalBomb extends Bomb {

    /** F02.2.1 #3. */
    public static final double FUSE_SECONDS = 3.0;
    /** F05.3.1, Aturan Umum Boss 5. */
    public static final int BOSS_DAMAGE = 1;

    public NormalBomb(PlayerAgent owner, Position position) {
        super(BombType.NORMAL, owner, position, FUSE_SECONDS, owner.blastRange());
    }

    @Override
    protected int bossDamage() {
        return BOSS_DAMAGE;
    }

    /** F04.2.3 #2. */
    @Override
    protected boolean breaksReinforced() {
        return false;
    }

    @Override
    public SpriteId sprite() {
        return SpriteId.BOMB_NORMAL;
    }
}
