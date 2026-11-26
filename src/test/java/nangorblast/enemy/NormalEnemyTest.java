package nangorblast.enemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.EntityKind;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.event.Events;
import nangorblast.core.fake.FakeWorld;

class NormalEnemyTest {

    private static final Position START = new Position(1, 1);

    private static NormalEnemy patroller(FakeWorld world) {
        List<Position> path = List.of(new Position(1, 1), new Position(2, 1), new Position(3, 1));
        NormalEnemy enemy = new NormalEnemy(START, new PatrolBehavior(path));
        world.spawn(enemy);
        return enemy;
    }

    @Test
    void hasSpecAttributes() {
        NormalEnemy enemy = patroller(FakeWorld.of("#####", "#...#", "#####"));
        assertEquals(1, enemy.health());
        assertEquals(1, enemy.maxHealth());
        assertEquals(Rules.SCORE_NORMAL_ENEMY, enemy.scoreValue());
        assertEquals(NormalEnemy.BASE_SPEED, enemy.speed());
        assertTrue(enemy.isActive());
        assertFalse(enemy.isBoss());
        assertTrue(enemy.dealsContactDamage());
        assertTrue(enemy.requiredForWin());
        assertEquals(EntityKind.ENEMY, enemy.kind());
        assertTrue(enemy.asHostile().isPresent());
    }

    @Test
    void stepsAtItsSpeed() {
        FakeWorld world = FakeWorld.of("#####", "#...#", "#####");
        NormalEnemy enemy = patroller(world);

        world.tick(0.1);
        assertEquals(new Position(2, 1), enemy.position());
        assertEquals(Direction.RIGHT, enemy.direction());

        world.tick(0.1); // cooldown is 1 / 2.0 = 0.5 s, so it waits
        assertEquals(new Position(2, 1), enemy.position());

        world.tick(0.5);
        assertEquals(new Position(3, 1), enemy.position());
    }

    @Test
    void diesToAnExplosionAndPublishesItsScore() {
        FakeWorld world = FakeWorld.of("#####", "#...#", "#####");
        NormalEnemy enemy = patroller(world);

        world.damageAt(START, DamageSource.of(DamageKind.EXPLOSION, world.nextActivationId()));

        assertFalse(enemy.isActive());
        assertEquals(0, enemy.health());
        List<Events.EnemyDefeated> defeated = world.published(Events.EnemyDefeated.class);
        assertEquals(1, defeated.size());
        assertEquals(Rules.SCORE_NORMAL_ENEMY, defeated.get(0).scoreValue());
        assertFalse(defeated.get(0).boss());
    }

    @Test
    void ignoresDamageThatIsNotAnExplosion() {
        FakeWorld world = FakeWorld.of("#####", "#...#", "#####");
        NormalEnemy enemy = patroller(world);

        world.damageAt(START, DamageSource.of(DamageKind.BOSS_ATTACK, world.nextActivationId()));

        assertTrue(enemy.isActive());
        assertTrue(world.published(Events.EnemyDefeated.class).isEmpty());
    }

    @Test
    void scoresOnlyOnceWhenHitTwice() {
        FakeWorld world = FakeWorld.of("#####", "#...#", "#####");
        NormalEnemy enemy = patroller(world);

        enemy.onHit(DamageSource.of(DamageKind.EXPLOSION, 1), world);
        enemy.onHit(DamageSource.of(DamageKind.EXPLOSION, 2), world);

        assertEquals(1, world.published(Events.EnemyDefeated.class).size());
    }

    @Test
    void blocksOtherMovers() {
        FakeWorld world = FakeWorld.of("#####", "#...#", "#####");
        NormalEnemy first = patroller(world);
        NormalEnemy second = new NormalEnemy(new Position(3, 1), new PatrolBehavior(List.of(new Position(3, 1))));
        world.spawn(second);

        assertTrue(world.isBlocked(START, second));
        assertFalse(world.isBlocked(START, first));
    }
}
