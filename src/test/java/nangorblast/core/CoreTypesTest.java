package nangorblast.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import nangorblast.core.event.Events;

class CoreTypesTest {

    @Test
    void positionMovesAndMeasuresDistance() {
        Position p = new Position(2, 3);
        assertEquals(new Position(2, 2), p.translate(Direction.UP));
        assertEquals(new Position(5, 3), p.translate(Direction.RIGHT, 3));
        assertEquals(5, p.manhattan(new Position(4, 6)));
        assertEquals(3, p.chebyshev(new Position(4, 6)));
    }

    @Test
    void directionOpposites() {
        for (Direction d : Direction.values()) {
            assertEquals(d, d.opposite().opposite());
            assertEquals(new Position(0, 0), new Position(0, 0).translate(d).translate(d.opposite()));
        }
        assertTrue(Direction.LEFT.isHorizontal());
        assertFalse(Direction.UP.isHorizontal());
    }

    @Test
    void gridStoresCellsAndKnowsNeighbors() {
        Grid<String> grid = Grid.of(3, 2, p -> p.x() + "," + p.y());
        assertEquals("2,1", grid.get(new Position(2, 1)));
        grid.set(new Position(0, 0), "changed");
        assertEquals("changed", grid.get(new Position(0, 0)));
        assertEquals(2, grid.neighbors(new Position(0, 0)).size());
        assertEquals(3, grid.neighbors(new Position(1, 0)).size());
        assertEquals(6, grid.positions().size());
        assertFalse(grid.inBounds(new Position(3, 0)));
        assertThrows(IndexOutOfBoundsException.class, () -> grid.get(new Position(-1, 0)));

        Grid<String> copy = grid.copy();
        copy.set(new Position(1, 1), "copy only");
        assertEquals("1,1", grid.get(new Position(1, 1)));
    }

    @Test
    void eventBusDeliversByTypeIncludingSupertypes() {
        EventBus bus = new EventBus();
        List<Object> blocks = new ArrayList<>();
        List<Object> all = new ArrayList<>();
        bus.subscribe(Events.BlockDestroyed.class, blocks::add);
        bus.subscribe(GameEvent.class, all::add);

        bus.publish(new Events.BlockDestroyed(new Position(1, 1)));
        bus.publish(new Events.BossPhaseChanged(2));

        assertEquals(1, blocks.size());
        assertEquals(2, all.size());
    }

    @Test
    void eventBusAllowsPublishingFromAListener() {
        EventBus bus = new EventBus();
        List<Object> phases = new ArrayList<>();
        bus.subscribe(Events.BlockDestroyed.class, e -> bus.publish(new Events.BossPhaseChanged(2)));
        bus.subscribe(Events.BossPhaseChanged.class, phases::add);
        bus.publish(new Events.BlockDestroyed(new Position(0, 0)));
        assertEquals(1, phases.size());
    }

    @Test
    void snapshotRejectsWrongCellCount() {
        assertThrows(IllegalArgumentException.class, () -> new GameSnapshot(1, GameState.PLAYING,
                GameSnapshot.Screen.GAME, 2, 2, List.of(SpriteId.FLOOR), List.of(), Optional.empty(), 0, 0,
                "", List.of(), 0, List.of(), "", false));
    }

    @Test
    void damageSourceDefaultsMatchNormalBombRules() {
        DamageSource source = DamageSource.of(DamageKind.EXPLOSION, 7);
        assertEquals(1, source.bossDamage());
        assertFalse(source.breaksReinforced());
        assertEquals(DamageSource.NO_OWNER, source.ownerId());
        assertEquals(7, source.activationId());
    }

    @Test
    void spriteLayersFollowDesignDrawOrder() {
        // DESIGN.md: warning or explosion > player > boss > enemy > bomb > power-up > tile.
        assertTrue(SpriteId.EXPLOSION.layer() > SpriteId.PLAYER.layer());
        assertTrue(SpriteId.PLAYER.layer() > SpriteId.BOSS.layer());
        assertTrue(SpriteId.BOSS.layer() > SpriteId.ENEMY.layer());
        for (SpriteId bomb : List.of(SpriteId.BOMB_NORMAL, SpriteId.BOMB_PUMPED, SpriteId.BOMB_REMOTE)) {
            assertTrue(SpriteId.ENEMY.layer() > bomb.layer(), bomb.name());
            assertTrue(bomb.layer() > SpriteId.POWERUP_HEART.layer(), bomb.name());
        }
        assertTrue(SpriteId.POWERUP_HEART.layer() > SpriteId.ICE.layer());
    }
}
