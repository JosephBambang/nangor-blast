package nangorblast.core;

/** Creates Normal Enemies and the boss (E-01, E-03). Implemented by the enemy stream. */
public interface EnemyFactory {

    /**
     * @param index 0-4, the spawn's order in the map; lets the stream assign patrol or chase
     * @param spawn the spawn point
     * @param map   the loaded map, for example to derive a patrol path
     */
    Entity createNormalEnemy(int index, Position spawn, MapData map);

    /** Creates the map's boss (Mantis for White Glacier). */
    Entity createBoss(Position spawn, MapData map);
}
