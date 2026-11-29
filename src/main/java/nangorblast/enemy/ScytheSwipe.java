package nangorblast.enemy;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Direction;
import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;

/**
 * Scythe Swipe (F05.3.5): Mantis swings at the 3 tiles in front of it, side by side. In phase 2
 * the area grows to 3 wide and 2 deep. The boss is vulnerable afterwards. A block stops the
 * swing: the tile behind a block is not hit (F05.3.1, Aturan Umum Boss 8).
 */
public class ScytheSwipe implements AttackPattern {

    /** Active time and reach in front of the boss (F05.3.5). */
    public static final double DURATION_SECONDS = 1.0;
    public static final int DEPTH = 1;
    public static final int DEPTH_PHASE_TWO = 2;

    /** Only when the player stands where the swing would land. */
    @Override
    public boolean canUse(BossEnemy boss, GameWorld world) {
        return boss.nearestPlayer(world)
                .map(PlayerAgent::position)
                .map(p -> area(boss.position(), BossEnemy.towards(boss.position(), p), boss.phase(), world).contains(p))
                .orElse(false);
    }

    @Override
    public List<Position> targetTiles(BossEnemy boss, GameWorld world) {
        return area(boss.position(), boss.direction(), boss.phase(), world);
    }

    /** The tiles hit when a boss at {@code from} faces {@code facing}. */
    static List<Position> area(Position from, Direction facing, int phase, GameWorld world) {
        int depth = phase >= 2 ? DEPTH_PHASE_TWO : DEPTH;
        Direction side = facing.isHorizontal() ? Direction.DOWN : Direction.RIGHT;
        List<Position> tiles = new ArrayList<>();
        for (int offset = -1; offset <= 1; offset++) {
            for (int d = 1; d <= depth; d++) {
                Position p = from.translate(facing, d).translate(side, offset);
                if (!world.isWalkable(p)) {
                    break; // the swing stops at a block
                }
                tiles.add(p);
            }
        }
        return tiles;
    }

    @Override
    public double duration(int phase) {
        return DURATION_SECONDS;
    }

    @Override
    public boolean makesVulnerable() {
        return true;
    }
}
