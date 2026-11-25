package nangorblast.enemy;

import java.util.Optional;

import nangorblast.core.Direction;
import nangorblast.core.GameWorld;

/**
 * How a Normal Enemy chooses its next step (Strategy pattern). {@link NormalEnemy} asks its
 * behavior for a direction each time it may move, so patrol and chase (E-02) are separate
 * classes that can be swapped without changing the enemy.
 */
public interface EnemyBehavior {

    /** The direction to step next, or empty to stay in place this time. */
    Optional<Direction> nextMove(Enemy enemy, GameWorld world);
}
