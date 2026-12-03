package nangorblast.enemy;

import java.util.Objects;
import java.util.Set;

import nangorblast.core.Difficulty;
import nangorblast.core.EnemyFactory;
import nangorblast.core.Entity;
import nangorblast.core.MapData;
import nangorblast.core.Position;

/**
 * Creates the enemies of a map (Factory pattern). Every Normal Enemy has a patrol path: the
 * longest straight line through its spawn point. Three of the five only patrol; the two in
 * {@link #CHASE_INDICES} also chase (F05.2, group decision: 3 patrol and 2 chase). The boss is
 * a {@link Mantis} that fights inside {@link #WHITE_GLACIER_ARENA}.
 */
public class DefaultEnemyFactory implements EnemyFactory {

    /**
     * Spawn indices, in map order, of the chase enemies. On White Glacier these are the two
     * spawns farthest from the player, so no enemy starts within its detection range.
     */
    public static final Set<Integer> CHASE_INDICES = Set.of(2, 4);

    /**
     * Mantis's arena on White Glacier (PRD pending #10): columns 6 to 13 and rows 6 to 9 of the
     * F07.3.4 layout (1-based), the bottom-right room around the boss spawn {@code B}.
     */
    public static final Arena WHITE_GLACIER_ARENA = new Arena(5, 5, 12, 8);

    /** Radius of the square arena used when the boss spawn is not inside {@link #WHITE_GLACIER_ARENA}. */
    public static final int FALLBACK_ARENA_RADIUS = 3;

    private final Difficulty difficulty;

    /** The enemies of the spec (Hard). */
    public DefaultEnemyFactory() {
        this(Difficulty.DEFAULT);
    }

    /** Enemies for a mode of the BXX bonus: slower Normal Enemies and Hatchlings, and a weaker Mantis. */
    public DefaultEnemyFactory(Difficulty difficulty) {
        this.difficulty = Objects.requireNonNull(difficulty, "difficulty");
    }

    private double enemySpeed() {
        return NormalEnemy.BASE_SPEED * difficulty.enemySpeedShare();
    }

    @Override
    public Entity createNormalEnemy(int index, Position spawn, MapData map) {
        PatrolBehavior patrol = PatrolBehavior.alongLongestLine(spawn, map.tiles());
        EnemyBehavior behavior = CHASE_INDICES.contains(index) ? new ChaseBehavior(patrol) : patrol;
        return new NormalEnemy(spawn, behavior, enemySpeed());
    }

    @Override
    public Entity createBoss(Position spawn, MapData map) {
        return new Mantis(spawn, arenaFor(spawn, map), difficulty.scaledHealth(Mantis.MAX_HEALTH), enemySpeed());
    }

    /** {@link #WHITE_GLACIER_ARENA} if it holds the boss spawn, otherwise a square around the spawn. */
    static Arena arenaFor(Position bossSpawn, MapData map) {
        if (WHITE_GLACIER_ARENA.contains(bossSpawn)
                && WHITE_GLACIER_ARENA.maxX() < map.tiles().width() && WHITE_GLACIER_ARENA.maxY() < map.tiles().height()) {
            return WHITE_GLACIER_ARENA;
        }
        return Arena.around(bossSpawn, FALLBACK_ARENA_RADIUS, map.tiles().width(), map.tiles().height());
    }
}
