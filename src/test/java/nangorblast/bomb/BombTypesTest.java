package nangorblast.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import nangorblast.core.BombType;
import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.fake.FakeWorld;
import nangorblast.player.Player;

/** F02.2: fuse, range, and damage of each bomb type (A-01, A-02, A-03). */
class BombTypesTest {

    private final FakeWorld world = FakeWorld.of("#######", "#.....#", "#######");

    @Test
    void normalBombExplodesAfterThreeSeconds() {
        Bomb bomb = Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 3, 1);
        Arsenal.run(world, 2.9);
        assertTrue(bomb.isActive());
        Arsenal.run(world, 0.1);
        assertFalse(bomb.isActive(), "F02.2.1 #3");
    }

    @Test
    void pumpedBombExplodesAfterFourAndAHalfSeconds() {
        Bomb bomb = Arsenal.place(world, BombType.PUMPED, Arsenal.owner(), 3, 1);
        Arsenal.run(world, 4.4);
        assertTrue(bomb.isActive());
        Arsenal.run(world, 0.1);
        assertFalse(bomb.isActive(), "F02.2.2 #3");
    }

    @Test
    void remoteBombNeverExplodesByItself() {
        Bomb bomb = Arsenal.place(world, BombType.REMOTE, Arsenal.owner(), 3, 1);
        Arsenal.run(world, 300);
        assertTrue(bomb.isActive(), "F02.2.3 #2");
        bomb.detonate(world);
        assertFalse(bomb.isActive());
    }

    @Test
    void rangeFollowsThePlayerAndPumpedAddsTwoUpToSeven() {
        for (int range = 1; range <= 5; range++) {
            Player owner = Arsenal.ownerWithRange(range);
            assertEquals(range, Arsenal.place(world, BombType.NORMAL, owner, 3, 1).blastRange(), "F02.2.1 #4");
            assertEquals(range, Arsenal.place(world, BombType.REMOTE, owner, 3, 1).blastRange(), "F02.2.3 #4");
            assertEquals(range + 2, Arsenal.place(world, BombType.PUMPED, owner, 3, 1).blastRange(), "F02.2.2 #4, #5");
        }
        assertEquals(7, PumpedBomb.MAX_RANGE);
    }

    @Test
    void rangeIsFixedWhenPlaced() {
        Player owner = Arsenal.owner();
        Bomb bomb = Arsenal.place(world, BombType.NORMAL, owner, 3, 1);
        owner.increaseBlastRange();
        assertEquals(1, bomb.blastRange());
    }

    @Test
    void bossDamageAndReinforcedBlocks() {
        assertDamage(BombType.NORMAL, 1, false);
        assertDamage(BombType.PUMPED, 2, true);  // F02.2.2 #6, #7
        assertDamage(BombType.REMOTE, 1, false); // F02.2.3 #5
    }

    private static void assertDamage(BombType type, int bossDamage, boolean reinforced) {
        FakeWorld room = FakeWorld.of("#####", "#...#", "#####");
        Arsenal.place(room, type, Arsenal.owner(), 2, 1).detonate(room);
        DamageSource source = Arsenal.explosion(room).source();
        assertEquals(bossDamage, source.bossDamage(), type.name());
        assertEquals(reinforced, source.breaksReinforced(), type.name());
        assertEquals(1, source.ownerId());
    }

    @Test
    void everyTypeHasItsOwnSprite() {
        long sprites = Arrays.stream(BombType.values())
                .map(t -> Arsenal.place(world, t, Arsenal.owner(), 3, 1).sprite()).distinct().count();
        assertEquals(BombType.values().length, sprites, "F02.3 #10");
    }

    @Test
    void onlyExplosionsTriggerABomb() {
        Bomb bomb = Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 3, 1);
        bomb.onHit(DamageSource.of(DamageKind.BOSS_ATTACK, 1), world);
        assertTrue(bomb.isActive());
        bomb.onHit(DamageSource.of(DamageKind.EXPLOSION, 2), world);
        assertFalse(bomb.isActive());
    }

    @Test
    void aPlacedBombDoesNotMove() {
        Bomb bomb = Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 3, 1);
        var before = bomb.position();
        Arsenal.run(world, 1.0);
        assertEquals(before, bomb.position(), "F02.3 #6");
    }
}
