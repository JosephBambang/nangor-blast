package nangorblast.enemy;

import java.util.Objects;

import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;

/**
 * A Normal Enemy (F05.2): one health, 100 points, and a movement {@link EnemyBehavior}.
 */
public class NormalEnemy extends Enemy {

    /** Tiles per second. Placeholder until the team settles base speeds (PRD pending #7). */
    public static final double BASE_SPEED = 2.0;

    private EnemyBehavior behavior;

    public NormalEnemy(Position position, EnemyBehavior behavior) {
        this(position, behavior, BASE_SPEED);
    }

    public NormalEnemy(Position position, EnemyBehavior behavior, double speed) {
        this(position, behavior, speed, Rules.SCORE_NORMAL_ENEMY);
    }

    /** For subclasses with their own score, such as {@link Hatchling}. */
    protected NormalEnemy(Position position, EnemyBehavior behavior, double speed, int scoreValue) {
        super(position, 1, speed, scoreValue);
        this.behavior = Objects.requireNonNull(behavior, "behavior");
    }

    @Override
    public void update(double dt, GameWorld world) {
        tickCooldown(dt);
        if (!canStep()) {
            return;
        }
        behavior.nextMove(this, world).ifPresent(dir -> tryStep(dir, world));
    }

    @Override
    public EntityKind kind() {
        return EntityKind.ENEMY;
    }

    @Override
    public SpriteId sprite() {
        return SpriteId.ENEMY;
    }

    @Override
    public boolean isBoss() {
        return false;
    }

    public EnemyBehavior behavior() {
        return behavior;
    }

    public void setBehavior(EnemyBehavior behavior) {
        this.behavior = Objects.requireNonNull(behavior, "behavior");
    }
}
