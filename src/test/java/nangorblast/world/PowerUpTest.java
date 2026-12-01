package nangorblast.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.bomb.BombFactory;
import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.EntityKind;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.event.Events;
import nangorblast.core.fake.FakeWorld;
import nangorblast.player.Player;

/** F06: power-ups and their drops (W-05). */
class PowerUpTest {

    private final FakeWorld world = FakeWorld.of("......");

    @Test
    void everyTypeAppliesItsEffect() {
        Player player = new Player(1, new Position(0, 0), new BombFactory());
        for (PowerUpType type : PowerUpType.values()) {
            type.apply(player);
        }
        assertEquals(2, player.bombCapacity(), "Bomb Up");
        assertEquals(2, player.blastRange(), "Fire Up");
        assertEquals(Player.BASE_SPEED * 1.5, player.speed(), "Speed Up");
        assertTrue(player.isRemoteUnlocked(), "Remote Detonator");
        assertEquals(4, player.lives(), "Heart");
    }

    @Test
    void symbolsAndSpritesFollowTheLegend() {
        assertEquals("+fsrh", Arrays.stream(PowerUpType.values()).map(t -> String.valueOf(t.symbol()))
                .reduce("", String::concat), "F07.2");
        assertEquals(SpriteId.POWERUP_REMOTE, PowerUpType.REMOTE_DETONATOR.sprite());
        assertTrue(PowerUpType.fromSymbol('D').isEmpty());
    }

    @Test
    void collectingRemovesThePowerUpAndCountsOnce() {
        Player first = new Player(1, new Position(0, 0), new BombFactory());
        Player second = new Player(2, new Position(0, 0), new BombFactory());
        PowerUp heart = new PowerUp(new Position(0, 0), PowerUpType.HEART);
        heart.collect(first, world);
        heart.collect(second, world);
        assertFalse(heart.isActive(), "F06.3 #2");
        assertEquals(4, first.lives());
        assertEquals(3, second.lives(), "B04 #4: only the player who took it");
        assertEquals(1, world.published(Events.PowerUpCollected.class).size());
    }

    @Test
    void explosionsDoNotRemoveAPowerUp() {
        PowerUp item = new PowerUp(new Position(1, 0), PowerUpType.FIRE_UP);
        world.spawn(item);
        world.damageAt(item.position(), DamageSource.of(DamageKind.EXPLOSION, 1));
        assertTrue(item.isActive(), "F03.2 #3");
        assertFalse(item.blocks(null));
    }

    @Test
    void aboutThirtyPercentOfTheBlocksDropEveryTypeEquallyOften() {
        int blocks = 20_000;
        FakeWorld big = FakeWorld.of("D".repeat(blocks), ".".repeat(blocks));
        // No player: nothing is guaranteed, so this measures only the random drop.
        new PowerUpDropSystem().install(big);
        for (int x = 0; x < blocks; x++) {
            big.destroyBlock(new Position(x, 0));
        }
        Map<SpriteId, Integer> counts = new HashMap<>();
        big.entities(EntityKind.POWER_UP).forEach(e -> counts.merge(e.sprite(), 1, Integer::sum));
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(0.30, total / (double) blocks, 0.015, "F06.3 #7");
        assertEquals(5, counts.size());
        counts.forEach((type, n) -> assertEquals(0.20, n / (double) total, 0.02, "F06.3 #8 " + type));
    }

    @Test
    void oneBlockAlwaysHidesARemoteDetonator() {
        Set<Integer> places = new HashSet<>();
        for (int game = 0; game < 50; game++) {
            FakeWorld room = FakeWorld.of("....", "DDDD", "....");
            for (int i = 0; i < game; i++) {
                room.random().nextInt(); // a different game each time
            }
            room.addPlayer(new Player(1, new Position(0, 0), new BombFactory()));
            new PowerUpDropSystem().install(room);
            for (int x = 0; x < 4; x++) {
                room.destroyBlock(new Position(x, 1));
            }
            var remotes = room.entities(EntityKind.POWER_UP).stream()
                    .filter(e -> e.sprite() == SpriteId.POWERUP_REMOTE).toList();
            assertFalse(remotes.isEmpty(), "F06.3 #9");
            remotes.forEach(e -> {
                places.add(e.position().x());
                assertTrue(room.isWalkable(e.position()), "F06.3 #4");
            });
        }
        assertEquals(4, places.size(), "a random block, not a fixed one");
    }

    @Test
    void theHiddenDetonatorIsInAReachableBlock() {
        for (int game = 0; game < 30; game++) {
            FakeWorld room = FakeWorld.of("..D#DDDD", "####DDDD");
            for (int i = 0; i < game; i++) {
                room.random().nextInt();
            }
            room.addPlayer(new Player(1, new Position(0, 0), new BombFactory()));
            new PowerUpDropSystem().install(room);
            room.destroyBlock(new Position(2, 0));
            assertEquals(SpriteId.POWERUP_REMOTE, room.entities(EntityKind.POWER_UP).get(0).sprite());
        }
    }

    @Test
    void aDetonatorOnTheMapReplacesTheHiddenOne() {
        int withRemote = 0;
        for (int game = 0; game < 40; game++) {
            FakeWorld room = FakeWorld.of("...", "D..");
            for (int i = 0; i < game; i++) {
                room.random().nextInt();
            }
            room.addPlayer(new Player(1, new Position(0, 0), new BombFactory()));
            room.spawn(new PowerUp(new Position(2, 0), PowerUpType.REMOTE_DETONATOR));
            new PowerUpDropSystem().install(room);
            room.destroyBlock(new Position(0, 1));
            withRemote += room.entities(EntityKind.POWER_UP).size() - 1;
        }
        assertTrue(withRemote < 25, "only the 30% chance is left: " + withRemote);
    }

    @Test
    void reinforcedBlocksDropNothing() {
        FakeWorld room = FakeWorld.of("R".repeat(200));
        new PowerUpDropSystem().install(room);
        for (int x = 0; x < 200; x++) {
            room.destroyBlock(new Position(x, 0));
        }
        assertTrue(room.entities(EntityKind.POWER_UP).isEmpty(), "F06.3 #7");
    }
}
