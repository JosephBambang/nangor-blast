package nangorblast.enemy;

import java.util.Set;

import nangorblast.core.EnemyFactory;
import nangorblast.core.Entity;
import nangorblast.core.MapData;
import nangorblast.core.Position;

/**
 * Creates the enemies of a map (Factory pattern). Every Normal Enemy has a patrol path: the
 * longest straight line through its spawn point. Three of the five only patrol; the two in
 * {@link #CHASE_INDICES} also chase (F05.2, group decision: 3 patrol and 2 chase). E-03 adds Mantis.
 */
public class DefaultEnemyFactory implements EnemyFactory {

    /**
     * Spawn indices, in map order, of the chase enemies. On White Glacier these are the two
     * spawns farthest from the player, so no enemy starts within its detection range.
     */
    public static final Set<Integer> CHASE_INDICES = Set.of(2, 4);

    @Override
    public Entity createNormalEnemy(int index, Position spawn, MapData map) {
        PatrolBehavior patrol = PatrolBehavior.alongLongestLine(spawn, map.tiles());
        EnemyBehavior behavior = CHASE_INDICES.contains(index) ? new ChaseBehavior(patrol) : patrol;
        return new NormalEnemy(spawn, behavior);
    }

    @Override
    public Entity createBoss(Position spawn, MapData map) {
        throw new UnsupportedOperationException("Mantis arrives with E-03");
    }
}
