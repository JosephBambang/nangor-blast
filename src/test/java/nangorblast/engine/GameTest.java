package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;
import nangorblast.core.event.Events;
import nangorblast.engine.stub.StubEnemy;
import nangorblast.engine.stub.StubTile;
import nangorblast.input.Commands;
import nangorblast.core.Direction;

class GameTest {

    private static final String[] ROOM = {
        "#######",
        "#P...X#",
        "#.D...#",
        "#######",
    };

    @Test
    void updatesFollowTheGameProcessOrder() {
        // F09.3: player action, then enemy loop, then bomb and map loop.
        Game game = TestSupport.game(ROOM);
        List<String> log = new ArrayList<>();
        game.spawn(new TestSupport.Recorder(EntityKind.BOMB, new Position(3, 1), log));
        game.spawn(new TestSupport.Recorder(EntityKind.ENEMY, new Position(3, 1), log));
        game.spawn(new TestSupport.Recorder(EntityKind.EXPLOSION, new Position(3, 1), log));
        game.spawn(new TestSupport.Recorder(EntityKind.BOSS, new Position(3, 1), log));
        game.tick(0.1);
        assertEquals(List.of("ENEMY", "BOSS", "BOMB", "EXPLOSION"), log);
    }

    @Test
    void timerCountsDownOnlyWhilePlaying() {
        Game game = TestSupport.game(ROOM);
        game.tick(1.5);
        assertEquals(299, game.timer());
        game.setGameState(GameState.PAUSED);
        game.tick(100);
        assertEquals(299, game.timer(), "F09.5: pause stops the timer");
    }

    @Test
    void entitiesStopUpdatingWhilePaused() {
        Game game = TestSupport.game(ROOM);
        List<String> log = new ArrayList<>();
        TestSupport.Recorder bomb = new TestSupport.Recorder(EntityKind.BOMB, new Position(3, 1), log);
        game.spawn(bomb);
        game.setGameState(GameState.PAUSED);
        game.tick(1);
        assertEquals(0, bomb.updates);
    }

    @Test
    void timerZeroLoses() {
        Game game = TestSupport.game(ROOM);
        game.tick(Rules.START_TIMER_SECONDS + 1);
        assertEquals(GameState.LOSE, game.gameState());
        assertEquals(0, game.score(), "F08.1 #5: no bonus on LOSE");
    }

    @Test
    void reachingTheExitWithEnemiesLeftDoesNotWin() {
        Game game = TestSupport.game(ROOM);
        game.spawn(StubEnemy.normal(new Position(1, 2)));
        walkTo(game, new Position(5, 1));
        assertEquals(new Position(5, 1), game.player().position());
        assertEquals(GameState.PLAYING, game.gameState());
    }

    @Test
    void winRequiresClearedEnemiesAndTheExitThenAddsTheBonus() {
        Game game = TestSupport.game(ROOM);
        StubEnemy enemy = StubEnemy.normal(new Position(1, 2));
        game.spawn(enemy);
        game.damageAt(enemy.position(), DamageSource.of(DamageKind.EXPLOSION, game.nextActivationId()));
        assertEquals(Rules.SCORE_NORMAL_ENEMY, game.score());

        walkTo(game, new Position(5, 1));
        assertEquals(GameState.WIN, game.gameState());
        int expected = Rules.SCORE_NORMAL_ENEMY + Rules.START_LIVES * Rules.SCORE_PER_LIFE
                + game.timer() * Rules.SCORE_PER_SECOND;
        assertEquals(expected, game.score(), "F08.1: 100 + 100 per life + 10 per second");
    }

    @Test
    void losingEveryLifeLoses() {
        Game game = TestSupport.game(ROOM);
        for (int i = 0; i < Rules.START_LIVES; i++) {
            game.player().asEntity().onHit(DamageSource.of(DamageKind.HAZARD, game.nextActivationId()), game);
            game.tick(Rules.RESPAWN_INVULNERABILITY_SECONDS + 0.1);
        }
        assertEquals(GameState.LOSE, game.gameState());
    }

    @Test
    void enemyContactCostsALife() {
        Game game = TestSupport.game(ROOM);
        List<Events.PlayerDamaged> hits = new ArrayList<>();
        game.events().subscribe(Events.PlayerDamaged.class, hits::add);
        game.spawn(StubEnemy.normal(game.player().position()));
        game.tick(0.01);
        assertEquals(Rules.START_LIVES - 1, game.player().lives());
        assertEquals(DamageKind.ENEMY_CONTACT, hits.get(0).cause());
    }

    @Test
    void playersCollectPowerUpsOnTheirTile() {
        Game game = TestSupport.game(ROOM);
        TestSupport.TestPowerUp heart = new TestSupport.TestPowerUp(new Position(2, 1));
        game.spawn(heart);
        game.execute(new Commands.Move(1, Direction.RIGHT));
        game.tick(0.01);
        assertEquals(1, heart.collected);
        assertEquals(Rules.START_LIVES + 1, game.player().lives());
        assertTrue(game.powerUps().isEmpty(), "F06.3 #2: removed after pickup");
    }

    @Test
    void destroyedBlockBecomesFloorAndPublishesAnEvent() {
        Game game = TestSupport.game(ROOM);
        List<Events.BlockDestroyed> destroyed = new ArrayList<>();
        game.events().subscribe(Events.BlockDestroyed.class, destroyed::add);
        Position block = new Position(2, 2);
        assertFalse(game.isWalkable(block));
        game.destroyBlock(block);
        assertEquals(StubTile.FLOOR, game.tileAt(block));
        assertTrue(game.isWalkable(block));
        assertEquals(1, destroyed.size());

        game.destroyBlock(new Position(0, 0)); // a wall is not destroyed
        assertEquals(StubTile.WALL, game.tileAt(new Position(0, 0)));
        assertEquals(1, destroyed.size());
    }

    @Test
    void blockingEntitiesStopMovement() {
        Game game = TestSupport.game(ROOM);
        game.spawn(StubEnemy.normal(new Position(2, 1)));
        assertTrue(game.isBlocked(new Position(2, 1), game.player().asEntity()));
        assertTrue(game.isBlocked(new Position(0, 1), game.player().asEntity()), "wall");
        assertTrue(game.isBlocked(new Position(-1, 1), game.player().asEntity()), "outside the map");
        assertFalse(game.isBlocked(new Position(1, 2), game.player().asEntity()));
    }

    @Test
    void nearestFreeTileSkipsOccupiedTiles() {
        Game game = TestSupport.game(ROOM);
        Position spawn = new Position(1, 1);
        game.spawn(StubEnemy.normal(new Position(2, 1)));
        // The player stands on the spawn; the next free tile below it is (1,2).
        assertEquals(new Position(1, 2), game.nearestFreeTile(spawn, null).orElseThrow());
        assertEquals(spawn, game.nearestFreeTile(spawn, game.player().asEntity()).orElseThrow());
    }

    @Test
    void entitiesAreKeptInOneCollectionPerKind() {
        Game game = TestSupport.game(ROOM);
        game.spawn(StubEnemy.normal(new Position(3, 1)));
        game.spawn(StubEnemy.boss(new Position(4, 1)));
        assertEquals(2, game.enemies().size());
        assertTrue(game.bombs().isEmpty());
        assertTrue(game.explosions().isEmpty());
        assertEquals(1, game.players().size());
    }

    @Test
    void snapshotShowsTheTopSpritePerCell() {
        Game game = TestSupport.game(ROOM);
        game.spawn(new TestSupport.TestPowerUp(new Position(3, 1)));
        game.spawn(StubEnemy.normal(new Position(3, 1)));
        SnapshotBuilder.MapView view = SnapshotBuilder.mapView(game);
        int width = game.width();
        assertEquals(SpriteId.ENEMY, view.cells().get(width + 3), "enemy over power-up");
        assertEquals(SpriteId.PLAYER, view.cells().get(width + 1));
        assertEquals(SpriteId.WALL, view.cells().get(0));
        assertEquals(SpriteId.EXIT, view.cells().get(width + 5));
    }

    private static void walkTo(Game game, Position target) {
        for (int i = 0; i < 40 && !game.player().position().equals(target) && !game.gameState().isOver(); i++) {
            Position at = game.player().position();
            Direction d = target.x() > at.x() ? Direction.RIGHT
                    : target.x() < at.x() ? Direction.LEFT
                    : target.y() > at.y() ? Direction.DOWN : Direction.UP;
            game.execute(new Commands.Move(1, d));
            game.tick(0.3);
        }
    }
}
