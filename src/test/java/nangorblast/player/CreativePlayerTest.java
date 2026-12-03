package nangorblast.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import nangorblast.bomb.BombFactory;
import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Difficulty;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.event.Events;
import nangorblast.core.fake.FakeWorld;

/** Creative mode (BXX): the player takes no damage of any kind. */
class CreativePlayerTest {

    private final FakeWorld world = FakeWorld.of(".....");

    @Test
    void creativePlayerIgnoresEveryKindOfDamage() {
        Player player = new Player(1, new Position(0, 0), new BombFactory(), Difficulty.CREATIVE);
        world.addPlayer(player);
        long activation = 1;
        for (DamageKind kind : DamageKind.values()) {
            player.onHit(DamageSource.of(kind, activation++), world);
        }
        assertEquals(Rules.START_LIVES, player.lives());
        assertTrue(world.published(Events.PlayerDamaged.class).isEmpty());
        assertTrue(player.isActive());
    }

    @Test
    void creativePlayerSurvivesItsOwnBomb() {
        Player player = new Player(1, new Position(0, 0), new BombFactory(), Difficulty.CREATIVE);
        world.addPlayer(player);
        player.placeBomb(world);
        for (int i = 0; i < 40; i++) {
            world.tick(0.1);
        }
        assertEquals(Rules.START_LIVES, player.lives());
        assertFalse(player.isInvulnerable(), "no blinking: the player is simply not hurt");
    }

    @Test
    void everyOtherModeTakesDamage() {
        for (Difficulty d : new Difficulty[] {Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD}) {
            PlayerAgent player = new DefaultPlayerFactory(d).createPlayer(1, new Position(0, 0));
            player.asEntity().onHit(DamageSource.of(DamageKind.ENEMY_CONTACT, 1), world);
            assertEquals(Rules.START_LIVES - 1, player.lives(), d.name());
        }
    }

    @Test
    void theFactoryMakesBothCoopPlayersUntouchable() {
        DefaultPlayerFactory factory = new DefaultPlayerFactory(Difficulty.CREATIVE);
        for (int id = 1; id <= 2; id++) {
            PlayerAgent player = factory.createPlayer(id, new Position(id, 0));
            player.asEntity().onHit(DamageSource.of(DamageKind.BOSS_ATTACK, id), world);
            assertEquals(Rules.START_LIVES, player.lives(), "player " + id);
        }
    }
}
