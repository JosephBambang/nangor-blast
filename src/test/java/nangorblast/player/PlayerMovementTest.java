package nangorblast.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import nangorblast.bomb.BombFactory;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.fake.FakeWorld;

/** F01.2.1 movement and F07.3.4 sliding (P-01, W-04). */
class PlayerMovementTest {

    private static final double STEP = 1.0 / Player.BASE_SPEED;

    @Test
    void movesInFourDirections() {
        for (Direction d : Direction.values()) {
            FakeWorld world = FakeWorld.of("...", "...", "...");
            Player player = join(world, 1, 1);
            player.requestMove(d, world);
            assertEquals(new Position(1, 1).translate(d), player.position(), "F01.2.1 #1");
            assertEquals(d, player.direction());
        }
    }

    @Test
    void wallsBlocksAndTheMapEdgeStopThePlayer() {
        FakeWorld world = FakeWorld.of("#.", "D.");
        Player player = join(world, 1, 0);
        player.requestMove(Direction.LEFT, world);
        player.requestMove(Direction.UP, world);
        player.requestMove(Direction.RIGHT, world);
        assertEquals(new Position(1, 0), player.position(), "F01.2.1 #2");
        assertEquals(Direction.RIGHT, player.direction(), "the player still turns");
    }

    @Test
    void anEnemyStopsThePlayer() {
        FakeWorld world = FakeWorld.of("...");
        Player player = join(world, 0, 0);
        world.spawn(new Obstacle(1, 0));
        player.requestMove(Direction.RIGHT, world);
        assertEquals(new Position(0, 0), player.position());
    }

    @Test
    void theSpeedLimitsTheSteps() {
        FakeWorld world = FakeWorld.of("......");
        Player player = join(world, 0, 0);
        player.requestMove(Direction.RIGHT, world);
        player.requestMove(Direction.RIGHT, world);
        assertEquals(1, player.position().x(), "F01.2.1 #3: one step per 1/speed seconds");
        world.tick(STEP);
        player.requestMove(Direction.RIGHT, world);
        assertEquals(2, player.position().x());
    }

    @Test
    void speedUpAddsHalfOfTheBaseSpeedUpToDouble() {
        Player player = new Player(1, new Position(0, 0), new BombFactory());
        player.increaseSpeed();
        assertEquals(Player.BASE_SPEED * 1.5, player.speed(), "F06.2");
        player.increaseSpeed();
        player.increaseSpeed();
        assertEquals(Player.BASE_SPEED * 2, player.speed());
    }

    @Test
    void iceCarriesThePlayerToTheFirstNormalTile() {
        FakeWorld world = FakeWorld.of("..III..");
        Player player = join(world, 1, 0);
        player.requestMove(Direction.RIGHT, world);
        assertTrue(player.isSliding());
        tick(world, 10);
        assertEquals(new Position(5, 0), player.position(), "F07.3.4 #2, #3");
        assertFalse(player.isSliding());
    }

    @Test
    void theSlideStopsBeforeABlockABombAndAnEnemy() {
        FakeWorld world = FakeWorld.of(".III#");
        assertEquals(new Position(3, 0), slideRight(world), "block");
        FakeWorld withEnemy = FakeWorld.of(".III.");
        withEnemy.spawn(new Obstacle(3, 0));
        assertEquals(new Position(2, 0), slideRight(withEnemy), "enemy");
        FakeWorld withBomb = FakeWorld.of(".III.");
        Player other = new Player(2, new Position(3, 0), new BombFactory());
        other.placeBomb(withBomb);
        assertEquals(new Position(2, 0), slideRight(withBomb), "F07.3.4 #4: bomb");
        assertEquals(new Position(3, 0), withBomb.entities(EntityKind.BOMB).get(0).position(),
                "a slide stops at a bomb and does not kick it");
    }

    private static Position slideRight(FakeWorld world) {
        Player player = join(world, 0, 0);
        player.requestMove(Direction.RIGHT, world);
        tick(world, 6);
        assertFalse(player.isSliding());
        return player.position();
    }

    @Test
    void keysDoNotTurnASlidingPlayer() {
        FakeWorld world = FakeWorld.of("......", ".III..", "......");
        Player player = join(world, 0, 1);
        player.requestMove(Direction.RIGHT, world);
        for (int i = 0; i < 2; i++) {
            player.requestMove(Direction.UP, world);
            world.tick(STEP);
            assertEquals(Direction.RIGHT, player.direction(), "F07.3.4 #2");
            assertEquals(1, player.position().y());
        }
    }

    @Test
    void aPlayerStoppedOnIceCanLeaveIt() {
        FakeWorld world = FakeWorld.of("...#", ".II#", "...#");
        Player player = join(world, 0, 1);
        player.requestMove(Direction.RIGHT, world);
        tick(world, 4);
        assertEquals(new Position(2, 1), player.position());
        player.requestMove(Direction.DOWN, world);
        assertEquals(new Position(2, 2), player.position());
    }

    @Test
    void theFactoryCreatesAPlayerEntityOnItsSpawn() {
        PlayerAgent player = new DefaultPlayerFactory().createPlayer(2, new Position(3, 4));
        assertEquals(2, player.playerId());
        assertEquals(new Position(3, 4), player.position());
        assertSame(player, player.asEntity().asPlayer().orElseThrow());
        assertEquals(SpriteId.PLAYER_TWO, player.asEntity().sprite());
    }

    private static Player join(FakeWorld world, int x, int y) {
        Player player = new Player(1, new Position(x, y), new BombFactory());
        world.addPlayer(player);
        return player;
    }

    private static void tick(FakeWorld world, int steps) {
        for (int i = 0; i < steps; i++) {
            world.tick(STEP);
        }
    }

    /** Stands still and blocks, like an enemy. */
    private static final class Obstacle extends Entity {
        Obstacle(int x, int y) {
            super(new Position(x, y));
        }

        @Override
        public boolean blocks(Entity mover) {
            return true;
        }

        @Override
        public EntityKind kind() {
            return EntityKind.ENEMY;
        }

        @Override
        public SpriteId sprite() {
            return SpriteId.ENEMY;
        }

        @Override
        public void update(double dt, GameWorld world) {
        }
    }
}
