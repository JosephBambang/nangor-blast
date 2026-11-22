package nangorblast.engine.stub;

import java.util.Optional;

import nangorblast.core.DamageSource;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.Hostile;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;
import nangorblast.core.event.Events;

/**
 * Placeholder enemy until E-01 (and boss until E-03): stands still, blocks players, dies to
 * damage. The boss stub has 8 health and is never vulnerable.
 */
public final class StubEnemy extends Entity implements Hostile {

    private static final int BOSS_HEALTH = 8;

    private final boolean boss;
    private int health;

    private StubEnemy(Position position, boolean boss) {
        super(position);
        this.boss = boss;
        this.health = boss ? BOSS_HEALTH : 1;
    }

    public static StubEnemy normal(Position position) {
        return new StubEnemy(position, false);
    }

    public static StubEnemy boss(Position position) {
        return new StubEnemy(position, true);
    }

    @Override
    public EntityKind kind() {
        return boss ? EntityKind.BOSS : EntityKind.ENEMY;
    }

    @Override
    public SpriteId sprite() {
        return boss ? SpriteId.BOSS : SpriteId.ENEMY;
    }

    @Override
    public void update(double dt, GameWorld world) {
        // Stands still.
    }

    @Override
    public boolean blocks(Entity mover) {
        return true;
    }

    @Override
    public void onHit(DamageSource source, GameWorld world) {
        if (!isVulnerable()) {
            return;
        }
        health--;
        if (health <= 0) {
            deactivate();
            world.events().publish(new Events.EnemyDefeated(position, scoreValue(), boss));
        }
    }

    @Override
    public Optional<Hostile> asHostile() {
        return Optional.of(this);
    }

    @Override
    public boolean isBoss() {
        return boss;
    }

    @Override
    public int health() {
        return health;
    }

    @Override
    public int maxHealth() {
        return boss ? BOSS_HEALTH : 1;
    }

    @Override
    public int scoreValue() {
        return boss ? Rules.SCORE_BOSS : Rules.SCORE_NORMAL_ENEMY;
    }

    @Override
    public boolean isVulnerable() {
        return !boss;
    }
}
