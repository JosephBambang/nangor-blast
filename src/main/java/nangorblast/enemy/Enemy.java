package nangorblast.enemy;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.GameWorld;
import nangorblast.core.Hostile;
import nangorblast.core.Position;
import nangorblast.core.event.Events;

/**
 * Base class of every enemy (F05.1): health, speed, score value, and the facing direction.
 * Position and the active flag come from {@link Entity}.
 *
 * <p>Enemies take damage only from explosions (F03.2 #5). Contact damage to the player is
 * applied by the engine for any {@link Hostile} that {@link #dealsContactDamage()}.
 */
public abstract class Enemy extends Entity implements Hostile {

    private static final Logger LOG = LoggerFactory.getLogger(Enemy.class);

    protected int health;
    protected final int maxHealth;
    protected double speed;
    protected final int scoreValue;
    protected Direction direction = Direction.DOWN;

    /** Seconds left before the enemy may take its next step. */
    private double moveCooldown;

    /** Activations that already damaged this enemy; each one counts once ({@link DamageSource#activationId()}). */
    private final Set<Long> damagedBy = new HashSet<>();

    protected Enemy(Position position, int maxHealth, double speed, int scoreValue) {
        super(position);
        if (maxHealth <= 0) {
            throw new IllegalArgumentException("maxHealth must be positive: " + maxHealth);
        }
        if (speed <= 0) {
            throw new IllegalArgumentException("speed must be positive: " + speed);
        }
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.speed = speed;
        this.scoreValue = scoreValue;
    }

    /** Counts down the movement cooldown; subclasses call this first in {@link #update}. */
    protected void tickCooldown(double dt) {
        moveCooldown = Math.max(0, moveCooldown - dt);
    }

    /** True when enough time has passed since the last step, given {@link #speed}. */
    protected boolean canStep() {
        return moveCooldown <= 0;
    }

    /**
     * Turns to {@code dir} and steps one tile if nothing blocks the way.
     *
     * @return true if the enemy moved
     */
    protected boolean tryStep(Direction dir, GameWorld world) {
        direction = dir;
        Position target = position.translate(dir);
        if (world.isBlocked(target, this)) {
            return false;
        }
        position = target;
        moveCooldown = 1.0 / speed;
        return true;
    }

    /** Blocks players and other enemies (F01.2.1 #2). The engine still lets an enemy reach a player's tile. */
    @Override
    public boolean blocks(Entity mover) {
        return true;
    }

    @Override
    public void onHit(DamageSource source, GameWorld world) {
        if (!isActive() || source.kind() != DamageKind.EXPLOSION || !isVulnerable()) {
            return;
        }
        if (!damagedBy.add(source.activationId())) {
            return; // an explosion hits its tiles on every tick but damages a target once
        }
        health = Math.max(0, health - damageFrom(source));
        if (health == 0) {
            deactivate();
            LOG.debug("{} defeated at {}", getClass().getSimpleName(), position);
            world.events().publish(new Events.EnemyDefeated(position, scoreValue, isBoss()));
        }
    }

    /** Damage one explosion deals to this enemy. Normal enemies take 1; the boss overrides this (F05.3.1 rule 5). */
    protected int damageFrom(DamageSource source) {
        return 1;
    }

    @Override
    public Optional<Hostile> asHostile() {
        return Optional.of(this);
    }

    @Override
    public int health() {
        return health;
    }

    @Override
    public int maxHealth() {
        return maxHealth;
    }

    @Override
    public int scoreValue() {
        return scoreValue;
    }

    public double speed() {
        return speed;
    }

    public Direction direction() {
        return direction;
    }
}
