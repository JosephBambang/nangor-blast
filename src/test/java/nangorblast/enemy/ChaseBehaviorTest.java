package nangorblast.enemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import nangorblast.core.BombType;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.fake.FakeWorld;

class ChaseBehaviorTest {

    /** A player that stands where the test puts it. */
    private static final class StillPlayer extends Entity implements PlayerAgent {
        private int lives = 3;

        StillPlayer(Position position) {
            super(position);
        }

        void moveTo(Position p) {
            position = p;
        }

        @Override public EntityKind kind() { return EntityKind.PLAYER; }
        @Override public SpriteId sprite() { return SpriteId.PLAYER; }
        @Override public void update(double dt, GameWorld world) { }
        @Override public Optional<PlayerAgent> asPlayer() { return Optional.of(this); }
        @Override public int playerId() { return 1; }
        @Override public Direction direction() { return Direction.DOWN; }
        @Override public int lives() { return lives; }
        @Override public boolean isInvulnerable() { return false; }
        @Override public int bombCapacity() { return 1; }
        @Override public int activeBombs() { return 0; }
        @Override public int blastRange() { return 1; }
        @Override public double speed() { return 4; }
        @Override public boolean isRemoteUnlocked() { return false; }
        @Override public BombType selectedBomb() { return BombType.NORMAL; }
        @Override public void requestMove(Direction direction, GameWorld world) { }
        @Override public void placeBomb(GameWorld world) { }
        @Override public void selectBomb(BombType type) { }
        @Override public void detonateRemote(GameWorld world) { }
        @Override public void increaseBombCapacity() { }
        @Override public void increaseBlastRange() { }
        @Override public void increaseSpeed() { }
        @Override public void unlockRemote() { }
        @Override public void addLife() { lives++; }
    }

    // Row 1 is a corridor; the enemy patrols columns 1 to 3. Column 7 is reachable only by row 1.
    private static final String[] MAP = {
            "##########",
            "#........#",
            "##########",
    };

    private static NormalEnemy chaser(FakeWorld world, Position start) {
        PatrolBehavior patrol = new PatrolBehavior(List.of(new Position(1, 1), new Position(2, 1), new Position(3, 1)));
        NormalEnemy enemy = new NormalEnemy(start, new ChaseBehavior(patrol));
        world.spawn(enemy);
        return enemy;
    }

    private static ChaseBehavior behavior(NormalEnemy enemy) {
        return (ChaseBehavior) enemy.behavior();
    }

    /** One tick long enough for one step. */
    private static void step(FakeWorld world, NormalEnemy enemy) {
        world.tick(1.0 / enemy.speed());
    }

    @Test
    void patrolsWhileThePlayerIsOutOfRange() {
        FakeWorld world = FakeWorld.of(MAP);
        world.addPlayer(new StillPlayer(new Position(8, 1))); // 7 tiles away
        NormalEnemy enemy = chaser(world, new Position(1, 1));

        step(world, enemy);
        step(world, enemy);
        step(world, enemy);

        assertEquals(ChaseState.PATROL, behavior(enemy).state());
        assertEquals(new Position(2, 1), enemy.position()); // 1 -> 2 -> 3 -> 2
    }

    @Test
    void chasesWhenThePlayerIsWithinThreeTiles() {
        FakeWorld world = FakeWorld.of(MAP);
        world.addPlayer(new StillPlayer(new Position(6, 1))); // 3 tiles from column 3
        NormalEnemy enemy = chaser(world, new Position(3, 1));

        step(world, enemy);

        assertEquals(ChaseState.CHASE, behavior(enemy).state());
        assertEquals(new Position(4, 1), enemy.position()); // left its patrol path
        step(world, enemy);
        step(world, enemy);
        assertEquals(new Position(6, 1), enemy.position()); // reached the player: contact
    }

    @Test
    void doesNotChaseAtFourTiles() {
        FakeWorld world = FakeWorld.of(MAP);
        world.addPlayer(new StillPlayer(new Position(7, 1)));
        NormalEnemy enemy = chaser(world, new Position(3, 1));

        step(world, enemy);

        assertEquals(ChaseState.PATROL, behavior(enemy).state());
        assertEquals(new Position(2, 1), enemy.position());
    }

    @Test
    void returnsToItsPathWhenThePlayerLeaves() {
        FakeWorld world = FakeWorld.of(MAP);
        StillPlayer player = new StillPlayer(new Position(7, 1));
        world.addPlayer(player);
        NormalEnemy enemy = chaser(world, new Position(5, 1)); // off its path, player 2 tiles away

        step(world, enemy);
        assertEquals(ChaseState.CHASE, behavior(enemy).state());
        assertEquals(new Position(6, 1), enemy.position());

        player.moveTo(new Position(9, 0)); // out of range (inside the wall row, unreachable)
        step(world, enemy);
        assertEquals(ChaseState.PATROL, behavior(enemy).state());
        assertEquals(new Position(5, 1), enemy.position()); // heading back to columns 1 to 3

        step(world, enemy);
        step(world, enemy);
        assertEquals(new Position(3, 1), enemy.position()); // back on the nearest path tile
        assertTrue(behavior(enemy).patrol().path().contains(enemy.position()));
        step(world, enemy);
        assertEquals(new Position(2, 1), enemy.position()); // patrolling again
    }

    @Test
    void ignoresAPlayerWithNoLivesLeft() {
        FakeWorld world = FakeWorld.of(MAP);
        StillPlayer player = new StillPlayer(new Position(4, 1));
        player.lives = 0;
        world.addPlayer(player);
        NormalEnemy enemy = chaser(world, new Position(3, 1));

        step(world, enemy);

        assertEquals(ChaseState.PATROL, behavior(enemy).state());
    }

    @Test
    void goesAroundAWall() {
        FakeWorld world = FakeWorld.of(
                "#######",
                "#..#..#",
                "#.....#",
                "#######");
        world.addPlayer(new StillPlayer(new Position(4, 1)));
        PatrolBehavior patrol = new PatrolBehavior(List.of(new Position(1, 1), new Position(2, 1)));
        NormalEnemy enemy = new NormalEnemy(new Position(2, 1), new ChaseBehavior(patrol));
        world.spawn(enemy);

        step(world, enemy);
        assertEquals(new Position(2, 2), enemy.position()); // down, because column 3 of row 1 is a wall
    }
}
