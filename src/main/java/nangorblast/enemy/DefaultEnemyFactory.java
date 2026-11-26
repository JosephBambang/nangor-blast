package nangorblast.enemy;

import nangorblast.core.EnemyFactory;
import nangorblast.core.Entity;
import nangorblast.core.MapData;
import nangorblast.core.Position;

/**
 * Creates the enemies of a map (Factory pattern). Every Normal Enemy patrols the longest
 * straight line through its spawn point. E-02 turns two of the five into chase enemies;
 * E-03 adds Mantis.
 */
public class DefaultEnemyFactory implements EnemyFactory {

    @Override
    public Entity createNormalEnemy(int index, Position spawn, MapData map) {
        return new NormalEnemy(spawn, PatrolBehavior.alongLongestLine(spawn, map.tiles()));
    }

    @Override
    public Entity createBoss(Position spawn, MapData map) {
        throw new UnsupportedOperationException("Mantis arrives with E-03");
    }
}
