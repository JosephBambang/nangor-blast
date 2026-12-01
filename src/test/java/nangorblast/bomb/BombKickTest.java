package nangorblast.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import nangorblast.core.BombType;
import nangorblast.core.Direction;
import nangorblast.core.EntityKind;
import nangorblast.core.Position;
import nangorblast.core.fake.FakeWorld;
import nangorblast.player.Player;

/** B02: a kicked bomb rolls until something stops it and explodes by the normal rules. */
class BombKickTest {

    private final FakeWorld world = FakeWorld.of("##########", "#........#", "##########");

    @Test
    void rollsUntilABlock() {
        Bomb bomb = Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 2, 1);
        bomb.kick(Direction.RIGHT);
        Arsenal.run(world, 1.5);
        assertEquals(new Position(8, 1), bomb.position());
        assertFalse(bomb.isRolling());
    }

    @Test
    void stopsAtTheMapEdge() {
        FakeWorld open = FakeWorld.of("....");
        Bomb bomb = Arsenal.place(open, BombType.NORMAL, Arsenal.owner(), 1, 0);
        bomb.kick(Direction.RIGHT);
        Arsenal.run(open, 1.0);
        assertEquals(new Position(3, 0), bomb.position());
    }

    @Test
    void stopsBeforeABombAnEnemyAndAPlayer() {
        Bomb blocker = Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 6, 1);
        assertEquals(new Position(5, 1), rollFrom(3, 1), "another bomb");
        blocker.deactivate();
        Arsenal.Target enemy = new Arsenal.Target(5, 1);
        world.spawn(enemy);
        assertEquals(new Position(4, 1), rollFrom(3, 1), "an enemy");
        enemy.deactivate();
        world.addPlayer(new Player(1, new Position(7, 1), new BombFactory()));
        assertEquals(new Position(6, 1), rollFrom(3, 1), "a player");
    }

    private Position rollFrom(int x, int y) {
        Bomb bomb = Arsenal.place(world, BombType.REMOTE, Arsenal.owner(), x, y);
        bomb.kick(Direction.RIGHT);
        Arsenal.run(world, 1.5);
        Position end = bomb.position();
        bomb.deactivate();
        return end;
    }

    @Test
    void rollsOverItemsThatDoNotBlock() {
        world.spawn(new Arsenal.Target(4, 1, EntityKind.POWER_UP, false));
        assertEquals(new Position(8, 1), rollFrom(2, 1));
    }

    @Test
    void theFuseKeepsRunningAndTheBombExplodesWhereItIs() {
        Bomb bomb = Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 2, 1);
        Arsenal.run(world, 2.8);
        bomb.kick(Direction.RIGHT);
        Arsenal.run(world, 0.2);
        assertFalse(bomb.isActive(), "3 s after it was placed");
        assertEquals(new Position(3, 1), Arsenal.explosion(world).position(), "0.2 s at 8 tiles/s");
    }

    @Test
    void aRollingBombThatMeetsAnExplosionGoesOff() {
        Arsenal.place(world, BombType.NORMAL, Arsenal.owner(), 5, 1).detonate(world);
        Bomb bomb = Arsenal.place(world, BombType.REMOTE, Arsenal.owner(), 2, 1);
        bomb.kick(Direction.RIGHT);
        Arsenal.run(world, 0.4);
        assertFalse(bomb.isActive());
    }

    @Test
    void walkingIntoABombKicksItAndDoesNotEnterItsTile() {
        Player player = new Player(1, new Position(1, 1), new BombFactory());
        world.addPlayer(player);
        Bomb bomb = Arsenal.place(world, BombType.REMOTE, Arsenal.owner(), 2, 1);
        player.requestMove(Direction.RIGHT, world);
        assertEquals(new Position(1, 1), player.position());
        assertTrue(bomb.isRolling());
        Arsenal.run(world, 1.5);
        assertEquals(new Position(8, 1), bomb.position());
    }

    @Test
    void aBombWithNoRoomStaysAndStillBlocks() {
        FakeWorld tight = FakeWorld.of("####", "#..#", "####");
        Player player = new Player(1, new Position(1, 1), new BombFactory());
        tight.addPlayer(player);
        Bomb bomb = Arsenal.place(tight, BombType.REMOTE, Arsenal.owner(), 2, 1);
        player.requestMove(Direction.RIGHT, tight);
        Arsenal.run(tight, 0.5);
        assertEquals(new Position(2, 1), bomb.position());
        assertEquals(new Position(1, 1), player.position());
    }
}
