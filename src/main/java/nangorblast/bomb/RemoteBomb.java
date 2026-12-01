package nangorblast.bomb;

import nangorblast.core.BombType;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;

/** The manual bomb (F02.2.3): no fuse; it explodes on DETONATE or when another explosion hits it. */
public class RemoteBomb extends Bomb {

    /** F02.2.3 #2: an infinite fuse never runs out. */
    private static final double NO_FUSE = Double.POSITIVE_INFINITY;
    /** F02.2.3 #5. */
    public static final int BOSS_DAMAGE = 1;

    public RemoteBomb(PlayerAgent owner, Position position) {
        super(BombType.REMOTE, owner, position, NO_FUSE, owner.blastRange());
    }

    @Override
    public boolean answersDetonator() {
        return true;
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
        return SpriteId.BOMB_REMOTE;
    }
}
