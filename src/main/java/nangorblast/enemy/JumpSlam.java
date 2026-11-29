package nangorblast.enemy;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;

/**
 * Jump Slam (F05.3.5): Mantis jumps to the player's tile, chosen when the warning starts, and
 * slams a 3 x 3 area centred on it; 5 x 5 in phase 2. The boss is vulnerable afterwards. It
 * only jumps inside its {@link Arena} (F05.3.1, Aturan Umum Boss 6); block tiles are not hit.
 */
public class JumpSlam implements AttackPattern {

    /** Active time, and the radius of the 3 x 3 and 5 x 5 areas (F05.3.5). */
    public static final double DURATION_SECONDS = 1.0;
    public static final int RADIUS = 1;
    public static final int RADIUS_PHASE_TWO = 2;

    private Position target;

    /** Only when a player stands inside the arena. */
    @Override
    public boolean canUse(BossEnemy boss, GameWorld world) {
        return boss.nearestPlayer(world).map(PlayerAgent::position).filter(boss.arena()::contains).isPresent();
    }

    /** The target is the player's tile when the warning starts (F05.3.5) and does not move after. */
    @Override
    public void aim(BossEnemy boss, GameWorld world) {
        target = boss.nearestPlayer(world).map(PlayerAgent::position).orElse(boss.position());
    }

    @Override
    public List<Position> targetTiles(BossEnemy boss, GameWorld world) {
        int radius = boss.phase() >= 2 ? RADIUS_PHASE_TWO : RADIUS;
        List<Position> tiles = new ArrayList<>();
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                Position p = new Position(target.x() + dx, target.y() + dy);
                if (world.isWalkable(p)) {
                    tiles.add(p);
                }
            }
        }
        return tiles;
    }

    /** Lands on the target, or the nearest free tile to it if something stands there, inside the arena. */
    @Override
    public void execute(BossEnemy boss, GameWorld world) {
        world.nearestFreeTile(target, boss)
                .filter(boss.arena()::contains)
                .ifPresent(boss::moveTo);
    }

    @Override
    public double duration(int phase) {
        return DURATION_SECONDS;
    }

    @Override
    public boolean makesVulnerable() {
        return true;
    }

    /** The tile chosen when the last warning started. */
    public Position target() {
        return target;
    }
}
