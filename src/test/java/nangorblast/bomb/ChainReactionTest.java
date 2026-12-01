package nangorblast.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import nangorblast.core.BombType;
import nangorblast.core.EntityKind;
import nangorblast.core.Position;
import nangorblast.core.event.Events;
import nangorblast.core.fake.FakeWorld;

/** F02.3 #7, #8 and F03.2 #6: bombs that set each other off. */
class ChainReactionTest {

    @Test
    void anExplosionTriggersTheNextBombAtOnce() {
        FakeWorld world = FakeWorld.of("#######", "#.....#", "#######");
        Bomb first = Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 1, 1);
        Bomb second = Arsenal.place(world, BombType.REMOTE, Arsenal.owner(), 2, 1);
        first.detonate(world);
        assertFalse(second.isActive(), "F02.3 #7");
        assertEquals(2, world.entities(EntityKind.EXPLOSION).size());
    }

    @Test
    void bombsOutOfReachAreNotTriggered() {
        FakeWorld world = FakeWorld.of("#######", "#.....#", "#######");
        Bomb far = Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 3, 1);
        Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 1, 1).detonate(world);
        assertTrue(far.isActive());
    }

    @Test
    void aBlockShieldsTheBombBehindItEvenWhenItBreaks() {
        FakeWorld world = FakeWorld.of("#######", "#..D..#", "#######");
        Bomb behind = Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 4, 1);
        Arsenal.place(world, BombType.NORMAL, Arsenal.ownerWithRange(5), 2, 1).detonate(world);
        assertTrue(world.isWalkable(new Position(3, 1)));
        assertTrue(behind.isActive());
    }

    @Test
    void aChainAcrossTheWholeMapEndsInOneStepWithOneExplosionPerBomb() {
        String[] rows = new String[10];
        rows[0] = "##############";
        rows[9] = rows[0];
        for (int y = 1; y < 9; y++) {
            rows[y] = "#............#";
        }
        FakeWorld world = FakeWorld.of(rows);
        List<Bomb> bombs = new ArrayList<>();
        for (int y = 1; y < 9; y++) {
            for (int x = 1; x < 13; x++) {
                bombs.add(Arsenal.place(world, BombType.PUMPED, Arsenal.ownerWithRange(5), x, y));
            }
        }
        bombs.get(0).detonate(world);
        assertTrue(bombs.stream().noneMatch(Bomb::isActive), "F03.2 #6");
        assertEquals(bombs.size(), world.published(Events.BombExploded.class).size(), "F02.3 #8");
        Arsenal.run(world, 0.5);
        assertTrue(world.entities(EntityKind.EXPLOSION).isEmpty());
        assertEquals(bombs.size(), world.published(Events.BombExploded.class).size());
    }

    @Test
    void everyBlastOfAChainStopsAtTheSameBlock() {
        // Both bombs reach the block; the second must not pass through the gap the first one makes.
        FakeWorld world = FakeWorld.of("########", "#..D...#", "########");
        Bomb near = Arsenal.place(world, BombType.NORMAL, Arsenal.ownerWithRange(5), 4, 1);
        Bomb far = Arsenal.place(world, BombType.NORMAL, Arsenal.ownerWithRange(5), 5, 1);
        near.detonate(world);
        assertFalse(far.isActive());
        world.entities(EntityKind.EXPLOSION).forEach(
                e -> assertFalse(((Explosion) e).area().contains(new Position(2, 1)), "F03.2 #8"));
        assertEquals(1, world.published(Events.BlockDestroyed.class).size());
    }

    @Test
    void aBombPlacedIntoARunningExplosionGoesOff() {
        FakeWorld world = FakeWorld.of("#######", "#.....#", "#######");
        Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 1, 1).detonate(world);
        Arsenal.run(world, 0.2);
        Bomb late = Arsenal.place(world, BombType.REMOTE, Arsenal.owner(), 2, 1);
        Arsenal.run(world, 0.1);
        assertFalse(late.isActive());
    }
}
