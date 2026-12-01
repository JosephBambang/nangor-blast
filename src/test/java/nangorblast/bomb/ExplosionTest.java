package nangorblast.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.core.BombType;
import nangorblast.core.DamageKind;
import nangorblast.core.EntityKind;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.event.Events;
import nangorblast.core.fake.FakeWorld;

/** F03: area, blocks, duration, and targets of one explosion. */
class ExplosionTest {

    private static final String[] OPEN = {
        "#######",
        "#.....#",
        "#.....#",
        "#.....#",
        "#.....#",
        "#.....#",
        "#######",
    };

    @Test
    void spreadsInAPlusShape() {
        FakeWorld world = FakeWorld.of(OPEN);
        Arsenal.place(world, BombType.NORMAL, Arsenal.ownerWithRange(2), 3, 3).detonate(world);
        assertEquals(Set.of(at(3, 3), at(2, 3), at(1, 3), at(4, 3), at(5, 3), at(3, 2), at(3, 1), at(3, 4), at(3, 5)),
                Arsenal.explosion(world).area(), "F03.2 #1");
    }

    @Test
    void stopsBeforeAnIndestructibleBlock() {
        FakeWorld world = FakeWorld.of("#######", "#.#...#", "#######");
        Arsenal.place(world, BombType.NORMAL, Arsenal.ownerWithRange(3), 3, 1).detonate(world);
        assertEquals(Set.of(at(3, 1), at(4, 1), at(5, 1)), Arsenal.explosion(world).area(), "F03.2 #2, #7");
        assertTrue(world.published(Events.BlockDestroyed.class).isEmpty());
    }

    @Test
    void destroysOneDestructibleBlockPerDirectionAndStopsThere() {
        FakeWorld world = FakeWorld.of("########", "#.DD...#", "########");
        Arsenal.place(world, BombType.NORMAL, Arsenal.ownerWithRange(3), 4, 1).detonate(world);
        assertFalse(Arsenal.explosion(world).area().contains(at(3, 1)), "F03.2 #9: the block is not in the area");
        assertTrue(world.isWalkable(at(3, 1)), "F03.2 #8, #9");
        assertFalse(world.isWalkable(at(2, 1)), "F03.2 #8: no spread behind the block");
        assertEquals(1, world.published(Events.BlockDestroyed.class).size());
    }

    @Test
    void reinforcedBlockStopsEveryBombAndBreaksOnlyForPumped() {
        for (BombType type : BombType.values()) {
            FakeWorld world = FakeWorld.of("#######", "#..R..#", "#######");
            Arsenal.place(world, type, Arsenal.ownerWithRange(3), 2, 1).detonate(world);
            assertFalse(Arsenal.explosion(world).area().contains(at(3, 1)), type + " F03.2 #10");
            assertFalse(Arsenal.explosion(world).area().contains(at(4, 1)), type + " F03.2 #11");
            assertEquals(type == BombType.PUMPED, world.isWalkable(at(3, 1)), type + " F03.2 #10");
        }
    }

    @Test
    void passesOverIceAndTheExit() {
        FakeWorld world = FakeWorld.of("#######", "#..IX.#", "#######");
        Arsenal.place(world, BombType.NORMAL, Arsenal.ownerWithRange(3), 2, 1).detonate(world);
        assertTrue(Arsenal.explosion(world).area().containsAll(Set.of(at(3, 1), at(4, 1), at(5, 1))), "F03.2 #13, #14");
    }

    @Test
    void endsAtTheMapEdge() {
        FakeWorld world = FakeWorld.of("...", "...", "...");
        Arsenal.place(world, BombType.NORMAL, Arsenal.ownerWithRange(5), 1, 1).detonate(world);
        assertEquals(5, Arsenal.explosion(world).area().size());
    }

    @Test
    void lastsHalfASecondAndDrawsEveryTile() {
        FakeWorld world = FakeWorld.of(OPEN);
        Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 3, 3).detonate(world);
        assertEquals(5, world.entities(EntityKind.EFFECT).size());
        assertEquals(SpriteId.EXPLOSION, world.entities(EntityKind.EFFECT).get(0).sprite());
        Arsenal.run(world, 0.4);
        assertEquals(1, world.entities(EntityKind.EXPLOSION).size());
        Arsenal.run(world, 0.1);
        assertTrue(world.entities(EntityKind.EXPLOSION).isEmpty(), "F03.2 #1: 0.5 s");
        assertTrue(world.entities(EntityKind.EFFECT).isEmpty());
    }

    @Test
    void hitsWhoeverStandsOnTheAreaWithOneActivation() {
        FakeWorld world = FakeWorld.of(OPEN);
        Arsenal.Target inside = new Arsenal.Target(4, 3);
        Arsenal.Target diagonal = new Arsenal.Target(4, 4);
        world.spawn(inside);
        world.spawn(diagonal);
        Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 3, 3).detonate(world);
        Arsenal.run(world, 0.3);
        assertFalse(inside.hits.isEmpty(), "F03.2 #3");
        assertEquals(DamageKind.EXPLOSION, inside.hits.get(0).kind());
        assertEquals(1, inside.hits.stream().map(h -> h.activationId()).distinct().count(), "F02.3 #8");
        assertTrue(diagonal.hits.isEmpty());
    }

    @Test
    void hitsSomeoneWhoWalksInLater() {
        FakeWorld world = FakeWorld.of(OPEN);
        Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 3, 3).detonate(world);
        Arsenal.run(world, 0.2);
        Arsenal.Target late = new Arsenal.Target(3, 2);
        world.spawn(late);
        Arsenal.run(world, 0.1);
        assertFalse(late.hits.isEmpty());
    }

    private static Position at(int x, int y) {
        return new Position(x, y);
    }
}
