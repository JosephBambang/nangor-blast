package nangorblast.enemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;
import nangorblast.core.event.Events;
import nangorblast.core.fake.FakeWorld;

class BossEnemyTest {

    /** An attack on fixed tiles, for testing the cycle without real Mantis attacks. */
    private static final class FakeAttack implements AttackPattern {
        final List<Position> tiles;
        final boolean vulnerableAfter;
        boolean usable = true;
        int executed;
        AttackPattern followUp;

        FakeAttack(List<Position> tiles, boolean vulnerableAfter) {
            this.tiles = tiles;
            this.vulnerableAfter = vulnerableAfter;
        }

        @Override public boolean canUse(BossEnemy boss, GameWorld world) { return usable; }
        @Override public List<Position> targetTiles(BossEnemy boss, GameWorld world) { return tiles; }
        @Override public double duration(int phase) { return 1.0; }
        @Override public boolean makesVulnerable() { return vulnerableAfter; }
        @Override public void execute(BossEnemy boss, GameWorld world) { executed++; }

        @Override
        public Optional<AttackPattern> followUp(BossEnemy boss, GameWorld world) {
            AttackPattern next = followUp;
            followUp = null;
            return Optional.ofNullable(next);
        }
    }

    // Arena: columns 1 to 5. Column 7 is outside it.
    private static final String[] MAP = {
            "#########",
            "#.......#",
            "#.......#",
            "#########",
    };
    private static final Arena ARENA = new Arena(1, 1, 5, 2);
    private static final Position BOSS = new Position(3, 1);
    private static final Position HIT = new Position(3, 2);

    private static Mantis mantis(FakeWorld world, AttackPattern... attacks) {
        Mantis boss = new Mantis(BOSS, ARENA, List.of(attacks));
        world.spawn(boss);
        return boss;
    }

    /** Ticks in steps of 0.1 s. */
    private static void run(FakeWorld world, double seconds) {
        for (int i = 0; i < Math.round(seconds * 10); i++) {
            world.tick(0.1);
        }
    }

    @Test
    void hasSpecAttributes() {
        Mantis boss = mantis(FakeWorld.of(MAP));
        assertEquals(8, boss.maxHealth());
        assertEquals(8, boss.health());
        assertEquals(1, boss.phase());
        assertEquals(Rules.SCORE_BOSS, boss.scoreValue());
        assertTrue(boss.isBoss());
        assertTrue(boss.requiredForWin());
        assertFalse(boss.isVulnerable());
        assertEquals(EntityKind.BOSS, boss.kind());
        assertEquals(AttackPhase.IDLE, boss.attackPhase());
    }

    @Test
    void waitsUntilAPlayerEntersTheArena() {
        FakeWorld world = FakeWorld.of(MAP);
        TestPlayer player = new TestPlayer(new Position(7, 2));
        world.addPlayer(player);
        Mantis boss = mantis(world, new FakeAttack(List.of(HIT), true));

        run(world, 3);
        assertEquals(AttackPhase.IDLE, boss.attackPhase());
        assertFalse(boss.isEngaged());

        player.moveTo(new Position(5, 2));
        world.tick(0.1);
        assertTrue(boss.isEngaged());
        run(world, BossEnemy.FIRST_ATTACK_DELAY);
        assertEquals(AttackPhase.WARNING, boss.attackPhase());
    }

    @Test
    void warnsForOneSecondThenHitsThePlayerOnce() {
        FakeWorld world = FakeWorld.of(MAP);
        TestPlayer player = new TestPlayer(HIT);
        world.addPlayer(player);
        FakeAttack attack = new FakeAttack(List.of(HIT), true);
        Mantis boss = mantis(world, attack);

        world.tick(0.1);
        run(world, BossEnemy.FIRST_ATTACK_DELAY);
        assertEquals(AttackPhase.WARNING, boss.attackPhase());
        assertEquals(List.of(SpriteId.WARNING),
                world.entities(EntityKind.EFFECT).stream().map(e -> e.sprite()).toList());
        assertTrue(player.hits.isEmpty(), "no damage during the warning");

        run(world, BossEnemy.WARNING_SECONDS);
        assertEquals(AttackPhase.ATTACKING, boss.attackPhase());
        assertEquals(1, attack.executed);
        run(world, 0.8); // still active: no second hit from the same activation
        assertEquals(1, player.hits.size());
        assertEquals(DamageKind.BOSS_ATTACK, player.hits.get(0).kind());
    }

    @Test
    void targetIsFixedWhenTheWarningStarts() {
        FakeWorld world = FakeWorld.of(MAP);
        TestPlayer player = new TestPlayer(HIT);
        world.addPlayer(player);
        mantis(world, new FakeAttack(List.of(HIT), true));

        world.tick(0.1);
        run(world, BossEnemy.FIRST_ATTACK_DELAY);
        player.moveTo(new Position(1, 2)); // dodges during the warning
        run(world, BossEnemy.WARNING_SECONDS + 1.0);

        assertTrue(player.hits.isEmpty());
    }

    @Test
    void cooldownLastsFiveSecondsAndIsVulnerableForTheFirstFour() {
        FakeWorld world = FakeWorld.of(MAP);
        world.addPlayer(new TestPlayer(new Position(1, 1)));
        Mantis boss = mantis(world, new FakeAttack(List.of(HIT), true));

        world.tick(0.1);
        run(world, BossEnemy.FIRST_ATTACK_DELAY + BossEnemy.WARNING_SECONDS + 1.0);
        assertEquals(AttackPhase.COOLDOWN, boss.attackPhase());
        assertTrue(boss.isVulnerable());
        assertEquals(SpriteId.BOSS_VULNERABLE, boss.sprite());
        assertTrue(world.entities(EntityKind.EFFECT).isEmpty(), "markers removed");

        run(world, 4.1);
        assertFalse(boss.isVulnerable());
        assertEquals(AttackPhase.COOLDOWN, boss.attackPhase());

        run(world, 1.0);
        assertEquals(AttackPhase.WARNING, boss.attackPhase());
    }

    @Test
    void staysProtectedAfterAnAttackThatDoesNotMakeItVulnerable() {
        FakeWorld world = FakeWorld.of(MAP);
        world.addPlayer(new TestPlayer(new Position(1, 1)));
        Mantis boss = mantis(world, new FakeAttack(List.of(), false));

        world.tick(0.1);
        run(world, BossEnemy.FIRST_ATTACK_DELAY + BossEnemy.WARNING_SECONDS + 1.0);
        assertEquals(AttackPhase.COOLDOWN, boss.attackPhase());
        assertFalse(boss.isVulnerable());
    }

    @Test
    void neverRepeatsAnAttackWhileAnotherIsUsable() {
        FakeWorld world = FakeWorld.of(MAP);
        world.addPlayer(new TestPlayer(new Position(1, 1)));
        FakeAttack a = new FakeAttack(List.of(), false);
        FakeAttack b = new FakeAttack(List.of(), false);
        Mantis boss = mantis(world, a, b);

        world.tick(0.1);
        AttackPattern previous = null;
        for (int i = 0; i < 6; i++) {
            while (boss.attackPhase() != AttackPhase.WARNING) {
                world.tick(0.1);
            }
            assertNotEquals(previous, boss.attackPattern());
            previous = boss.attackPattern();
            while (boss.attackPhase() == AttackPhase.WARNING) {
                world.tick(0.1);
            }
        }
    }

    @Test
    void repeatsAnAttackWhenItIsTheOnlyUsableOne() {
        FakeWorld world = FakeWorld.of(MAP);
        world.addPlayer(new TestPlayer(new Position(1, 1)));
        FakeAttack a = new FakeAttack(List.of(), false);
        FakeAttack b = new FakeAttack(List.of(), false);
        b.usable = false;
        Mantis boss = mantis(world, a, b);

        world.tick(0.1);
        run(world, 1.0 + 1.0 + 1.0 + 5.0 + 0.2);
        assertEquals(AttackPhase.WARNING, boss.attackPhase());
        assertSame(a, boss.attackPattern());
    }

    @Test
    void waitsWhenNoAttackIsUsable() {
        FakeWorld world = FakeWorld.of(MAP);
        world.addPlayer(new TestPlayer(new Position(1, 1)));
        FakeAttack a = new FakeAttack(List.of(), false);
        a.usable = false;
        Mantis boss = mantis(world, a);

        run(world, 3);
        assertEquals(AttackPhase.IDLE, boss.attackPhase());
    }

    @Test
    void aFollowUpSkipsTheCooldown() {
        FakeWorld world = FakeWorld.of(MAP);
        world.addPlayer(new TestPlayer(new Position(1, 1)));
        FakeAttack first = new FakeAttack(List.of(), false);
        FakeAttack second = new FakeAttack(List.of(HIT), true);
        first.followUp = second;
        Mantis boss = mantis(world, first);

        world.tick(0.1);
        run(world, BossEnemy.FIRST_ATTACK_DELAY + BossEnemy.WARNING_SECONDS + 1.0);
        assertEquals(AttackPhase.WARNING, boss.attackPhase());
        assertSame(second, boss.attackPattern());
    }

    @Test
    void takesDamageOnlyWhileVulnerable() {
        FakeWorld world = FakeWorld.of(MAP);
        Mantis boss = mantis(world);

        boss.onHit(DamageSource.of(DamageKind.EXPLOSION, 1), world);
        assertEquals(8, boss.health());

        boss.vulnerable = true;
        boss.onHit(DamageSource.of(DamageKind.EXPLOSION, 2), world);
        assertEquals(7, boss.health());
        boss.onHit(new DamageSource.Damage(DamageKind.EXPLOSION, 3, 2, true, 1), world); // Pumped Bomb
        assertEquals(5, boss.health());
        boss.onHit(DamageSource.of(DamageKind.BOSS_ATTACK, 4), world);
        assertEquals(5, boss.health());
    }

    @Test
    void oneExplosionDamagesTheBossOnce() {
        FakeWorld world = FakeWorld.of(MAP);
        Mantis boss = mantis(world);

        boss.onHit(DamageSource.of(DamageKind.EXPLOSION, 1), world); // no damage yet, so it does not count
        boss.vulnerable = true;
        for (int tick = 0; tick < 15; tick++) { // 0.5 s at 30 ticks/s, two overlapping explosions
            boss.onHit(DamageSource.of(DamageKind.EXPLOSION, 1), world);
            boss.onHit(DamageSource.of(DamageKind.EXPLOSION, 2), world);
        }
        assertEquals(6, boss.health());
    }

    @Test
    void entersPhaseTwoAtHalfHealthOnce() {
        FakeWorld world = FakeWorld.of(MAP);
        Mantis boss = mantis(world);
        boss.vulnerable = true;

        for (int i = 0; i < 4; i++) {
            boss.onHit(DamageSource.of(DamageKind.EXPLOSION, i), world);
        }
        assertEquals(2, boss.phase());
        boss.onHit(DamageSource.of(DamageKind.EXPLOSION, 9), world);
        assertEquals(List.of(new Events.BossPhaseChanged(2)), world.published(Events.BossPhaseChanged.class));
    }

    @Test
    void dyingScoresFiveHundred() {
        FakeWorld world = FakeWorld.of(MAP);
        Mantis boss = mantis(world);
        boss.vulnerable = true;

        for (int i = 0; i < 8; i++) {
            boss.onHit(DamageSource.of(DamageKind.EXPLOSION, i), world);
        }
        assertFalse(boss.isActive());
        List<Events.EnemyDefeated> defeated = world.published(Events.EnemyDefeated.class);
        assertEquals(1, defeated.size());
        assertTrue(defeated.get(0).boss());
        assertEquals(Rules.SCORE_BOSS, defeated.get(0).scoreValue());
    }

    @Test
    void facesThePlayerWhenTheWarningStarts() {
        assertEquals(nangorblast.core.Direction.RIGHT, BossEnemy.towards(new Position(1, 1), new Position(4, 2)));
        assertEquals(nangorblast.core.Direction.UP, BossEnemy.towards(new Position(1, 5), new Position(2, 1)));
        assertEquals(nangorblast.core.Direction.LEFT, BossEnemy.towards(new Position(3, 3), new Position(1, 1)));
    }
}
