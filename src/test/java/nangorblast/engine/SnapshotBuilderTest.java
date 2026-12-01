package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.core.Direction;
import nangorblast.core.GameSnapshot.EntityView;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.input.Commands;

/** The positions, directions, and ground that the JavaFX view animates (B01). */
class SnapshotBuilderTest {

    private Game game;

    @BeforeEach
    void setUp() throws Exception {
        game = new GameInitializer(Wiring.defaultModules(), 1, 1).newGame(TestSupport.WHITE_GLACIER);
    }

    @Test
    void theGroundStaysVisibleUnderEntities() {
        game.spawn(new TestSupport.TestPowerUp(new Position(4, 1)));
        SnapshotBuilder.MapView view = SnapshotBuilder.mapView(game);
        assertEquals(SpriteId.POWERUP_HEART, view.cells().get(game.width() + 4));
        assertEquals(SpriteId.ICE, view.tiles().get(game.width() + 4));
    }

    @Test
    void everyEntityKeepsItsNumberWhileItMoves() {
        EntityView before = find(SpriteId.PLAYER);
        game.execute(new Commands.Move(1, Direction.DOWN));
        EntityView after = find(SpriteId.PLAYER);
        assertEquals(before.id(), after.id());
        assertEquals(before.position().translate(Direction.DOWN), after.position());
        List<EntityView> all = SnapshotBuilder.mapView(game).entities();
        assertEquals(all.size(), all.stream().map(EntityView::id).distinct().count());
    }

    @Test
    void directionAndSpeedComeFromTheEntity() {
        game.execute(new Commands.Move(1, Direction.RIGHT));
        EntityView player = find(SpriteId.PLAYER);
        assertEquals(Direction.RIGHT, player.direction());
        assertEquals(game.player().speed(), player.speed());
        assertTrue(find(SpriteId.ENEMY).speed() > 0);
        game.execute(new Commands.PlaceBomb(1));
        assertTrue(find(SpriteId.BOMB_NORMAL).speed() > 0, "a kicked bomb rolls");
    }

    @Test
    void entitiesComeInDrawingOrder() {
        game.execute(new Commands.PlaceBomb(1));
        List<Integer> layers = SnapshotBuilder.mapView(game).entities().stream().map(e -> e.sprite().layer()).toList();
        assertEquals(layers.stream().sorted().toList(), layers);
    }

    @Test
    void aRemovedEntityFreesItsNumber() {
        TestSupport.TestPowerUp first = new TestSupport.TestPowerUp(new Position(5, 1));
        game.spawn(first);
        long id = game.viewId(first);
        first.deactivate();
        game.tick(0.01);
        TestSupport.TestPowerUp second = new TestSupport.TestPowerUp(new Position(5, 1));
        game.spawn(second);
        assertNotEquals(id, game.viewId(second), "a new entity never continues an old animation");
    }

    private EntityView find(SpriteId sprite) {
        return SnapshotBuilder.mapView(game).entities().stream().filter(e -> e.sprite() == sprite).findFirst().orElseThrow();
    }
}
