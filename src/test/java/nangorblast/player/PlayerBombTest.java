package nangorblast.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.bomb.Bomb;
import nangorblast.bomb.BombFactory;
import nangorblast.core.BombType;
import nangorblast.core.Direction;
import nangorblast.core.EntityKind;
import nangorblast.core.Position;
import nangorblast.core.event.Events;
import nangorblast.core.fake.FakeWorld;

/** F01.2.5 and F02.3: placing, capacity, selection, and the detonator (A-01, A-02, A-03). */
class PlayerBombTest {

    private FakeWorld world;
    private Player player;

    @BeforeEach
    void setUp() {
        world = FakeWorld.of("..........");
        player = new Player(1, new Position(0, 0), new BombFactory());
        world.addPlayer(player);
    }

    @Test
    void placesTheSelectedBombOnItsTile() {
        player.placeBomb(world);
        Bomb bomb = bomb(0);
        assertEquals(player.position(), bomb.position(), "F02.3.1");
        assertEquals(BombType.NORMAL, bomb.type(), "F02.3 #1");
        assertEquals(1, player.activeBombs());
        assertEquals(1, world.published(Events.BombPlaced.class).size());
    }

    @Test
    void capacityLimitsTheBombs() {
        player.placeBomb(world);
        walk(Direction.RIGHT);
        player.placeBomb(world);
        assertEquals(1, world.entities(EntityKind.BOMB).size(), "F01.2.5 #1");
        player.increaseBombCapacity();
        player.placeBomb(world);
        assertEquals(2, world.entities(EntityKind.BOMB).size());
    }

    @Test
    void capacityComesBackAfterTheExplosionIsOver() {
        player.placeBomb(world);
        for (int i = 0; i < 4; i++) {
            walk(Direction.RIGHT);
        }
        run(3.0 - 4 * 0.3);
        assertEquals(1, world.entities(EntityKind.EXPLOSION).size());
        assertEquals(1, player.activeBombs(), "F01.2.5 #3: still exploding");
        run(0.5);
        assertEquals(0, player.activeBombs());
    }

    @Test
    void oneBombPerTile() {
        player.increaseBombCapacity();
        player.placeBomb(world);
        player.placeBomb(world);
        assertEquals(1, world.entities(EntityKind.BOMB).size(), "F02.3 #5");
    }

    @Test
    void thePlayerCanLeaveTheBombButNotReturn() {
        player.placeBomb(world);
        walk(Direction.RIGHT);
        assertEquals(new Position(1, 0), player.position(), "F01.2.5 #2: leaves");
        walk(Direction.LEFT);
        assertEquals(new Position(1, 0), player.position(), "F01.2.5 #2: no re-entry");
    }

    @Test
    void aSelectionHoldsAndNeverChangesPlacedBombs() {
        player.increaseBombCapacity();
        player.selectBomb(BombType.PUMPED);
        player.placeBomb(world);
        player.selectBomb(BombType.NORMAL);
        assertEquals(BombType.PUMPED, bomb(0).type(), "F02.3 #4");
        player.selectBomb(BombType.PUMPED);
        walk(Direction.RIGHT);
        player.placeBomb(world);
        assertEquals(BombType.PUMPED, bomb(1).type(), "F02.3 #2");
    }

    @Test
    void remoteNeedsTheDetonator() {
        player.selectBomb(BombType.REMOTE);
        assertEquals(BombType.NORMAL, player.selectedBomb(), "F02.2.3 #1");
        player.unlockRemote();
        player.selectBomb(BombType.REMOTE);
        assertEquals(BombType.REMOTE, player.selectedBomb());
    }

    @Test
    void detonateTriggersAllOwnRemoteBombsAndNothingElse() {
        Player other = new Player(2, new Position(9, 0), new BombFactory());
        world.addPlayer(other);
        other.unlockRemote();
        other.selectBomb(BombType.REMOTE);
        other.placeBomb(world);

        player.increaseBombCapacity();
        player.increaseBombCapacity();
        player.unlockRemote();
        player.placeBomb(world); // Normal
        walk(Direction.RIGHT);
        walk(Direction.RIGHT);
        walk(Direction.RIGHT);
        player.selectBomb(BombType.REMOTE);
        player.placeBomb(world);
        walk(Direction.RIGHT);
        walk(Direction.RIGHT);
        player.placeBomb(world);

        player.detonateRemote(world);
        assertEquals(2, world.published(Events.BombExploded.class).size(), "F02.2.3 #3");
        assertEquals(2, world.entities(EntityKind.BOMB).size(), "the Normal Bomb and the other player's bomb stay");
    }

    @Test
    void detonateWithoutRemoteBombsDoesNothing() {
        player.placeBomb(world);
        player.detonateRemote(world);
        assertTrue(world.published(Events.BombExploded.class).isEmpty(), "F02.3.3");
    }

    @Test
    void thePlayerIsHitByItsOwnBomb() {
        player.placeBomb(world);
        run(3.0);
        assertEquals(2, player.lives(), "F03.2 #4");
        run(2.5);
        assertEquals(2, player.lives(), "once per explosion");
    }

    private Bomb bomb(int index) {
        return (Bomb) world.entities(EntityKind.BOMB).get(index);
    }

    private void walk(Direction d) {
        player.requestMove(d, world);
        run(0.3);
    }

    private void run(double seconds) {
        for (int i = 0; i < Math.round(seconds * 10); i++) {
            world.tick(0.1);
        }
    }
}
