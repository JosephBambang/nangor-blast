package nangorblast.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.bomb.BombFactory;
import nangorblast.core.BombType;
import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;
import nangorblast.core.event.Events;
import nangorblast.core.fake.FakeWorld;

/** F01.2.2 lives and F01.2.4 respawn (P-02). */
class PlayerLivesTest {

    private static final Position SPAWN = new Position(0, 0);

    private FakeWorld world;
    private Player player;

    @BeforeEach
    void setUp() {
        world = FakeWorld.of("......", "......");
        player = new Player(1, SPAWN, new BombFactory());
        world.addPlayer(player);
    }

    @Test
    void startsWithTheSpecValues() {
        assertEquals(3, player.lives(), "F01.1");
        assertEquals(1, player.bombCapacity());
        assertEquals(1, player.blastRange());
        assertEquals(BombType.NORMAL, player.selectedBomb());
        assertFalse(player.isRemoteUnlocked());
    }

    @Test
    void everyDamageKindCostsOneLife() {
        for (DamageKind kind : DamageKind.values()) {
            Player victim = new Player(1, SPAWN, new BombFactory());
            victim.onHit(DamageSource.of(kind, 1), world);
            assertEquals(2, victim.lives(), "F01.2.2 #1 " + kind);
        }
    }

    @Test
    void oneActivationCostsOneLifeEvenAfterInvulnerabilityEnds() {
        DamageSource blast = DamageSource.of(DamageKind.EXPLOSION, 7);
        player.onHit(blast, world);
        run(2.0);
        player.onHit(blast, world);
        assertEquals(2, player.lives(), "F01.2.2 #2");
    }

    @Test
    void respawnsAtTheSpawnAndIsInvulnerableForOneAndAHalfSeconds() {
        player.requestMove(Direction.RIGHT, world);
        hit(1);
        assertEquals(SPAWN, player.position(), "F01.2.4 #1");
        assertEquals(SpriteId.PLAYER_INVULNERABLE, player.sprite());
        run(1.4);
        hit(2);
        assertEquals(2, player.lives(), "F01.2.2 #3");
        run(0.1);
        assertFalse(player.isInvulnerable(), "F01.2.4 #2: 1.5 s");
        hit(3);
        assertEquals(1, player.lives());
        assertEquals(2, world.published(Events.PlayerRespawned.class).size());
    }

    @Test
    void respawnsNextToATakenSpawn() {
        Player other = new Player(2, SPAWN, new BombFactory());
        player.requestMove(Direction.RIGHT, world);
        run(0.3);
        player.requestMove(Direction.RIGHT, world);
        world.addPlayer(other);
        hit(1);
        assertEquals(1, SPAWN.manhattan(player.position()), "F01.2.4 #3");
    }

    @Test
    void theLastLifeEndsTheGameForThePlayer() {
        for (int i = 1; i <= Rules.START_LIVES; i++) {
            hit(i);
            run(1.6);
        }
        assertEquals(0, player.lives());
        assertTrue(player.isOutOfLives(), "F01.2.2 #5");
        assertFalse(player.isActive());
        assertEquals(2, world.published(Events.PlayerRespawned.class).size(), "no respawn without lives");
    }

    @Test
    void powerUpEffectsSurviveALostLife() {
        player.increaseBombCapacity();
        player.increaseBlastRange();
        player.increaseSpeed();
        player.unlockRemote();
        hit(1);
        assertEquals(2, player.bombCapacity(), "F06.3 #5");
        assertEquals(2, player.blastRange());
        assertEquals(Player.BASE_SPEED * 1.5, player.speed());
        assertTrue(player.isRemoteUnlocked());
    }

    @Test
    void powerUpsStopAtTheirCaps() {
        for (int i = 0; i < 10; i++) {
            player.increaseBombCapacity();
            player.increaseBlastRange();
            player.addLife();
        }
        assertEquals(3, player.bombCapacity(), "F06.2");
        assertEquals(5, player.blastRange());
        assertEquals(5, player.lives());
    }

    @Test
    void aHitStopsASlide() {
        FakeWorld ice = FakeWorld.of("..IIII.");
        Player slider = new Player(1, new Position(1, 0), new BombFactory());
        ice.addPlayer(slider);
        slider.requestMove(Direction.RIGHT, ice);
        slider.onHit(DamageSource.of(DamageKind.ENEMY_CONTACT, 1), ice);
        ice.tick(1.0);
        assertEquals(new Position(1, 0), slider.position());
    }

    private void hit(long activation) {
        player.onHit(DamageSource.of(DamageKind.BOSS_ATTACK, activation), world);
    }

    private void run(double seconds) {
        for (int i = 0; i < Math.round(seconds * 10); i++) {
            world.tick(0.1);
        }
    }
}
