package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameState;
import nangorblast.core.InputEvent;
import nangorblast.core.MapData;
import nangorblast.core.PlayerAgent;
import nangorblast.core.PlayerFactory;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.engine.stub.StubEnemy;
import nangorblast.input.Commands;
import nangorblast.player.DefaultPlayerFactory;
import nangorblast.world.PowerUp;
import nangorblast.world.PowerUpType;

/** B04: two players, one map. */
class CoopTest {

    private static final String[] ROOM = {
        "########",
        "#P....X#",
        "#......#",
        "########",
    };

    private final Game game = coop();
    private final PlayerAgent first = game.players().get(0);
    private final PlayerAgent second = game.players().get(1);

    private static Game coop() {
        MapData map = TestSupport.map(ROOM);
        Game game = new Game(map, new Random(1), 300);
        PlayerFactory factory = new DefaultPlayerFactory();
        game.addPlayer(factory.createPlayer(1, map.playerSpawn()));
        game.addPlayer(factory.createPlayer(2, new Position(1, 2)));
        game.setGameState(GameState.PLAYING);
        return game;
    }

    @Test
    void eachPlayerHasItsOwnKeysPositionAndLives() {
        GameSession session = new GameSession(new GameInitializer(Wiring.defaultModules(), 1, 2),
                TestSupport.config().keyBindings(), TestSupport.WHITE_GLACIER);
        session.handle(InputEvent.of('1'));
        session.handle(InputEvent.of(InputEvent.Key.ENTER)); // Hard
        PlayerAgent one = session.game().players().get(0);
        PlayerAgent two = session.game().players().get(1);
        Position start = two.position();
        session.handle(InputEvent.of('d'));
        assertEquals(new Position(2, 1), one.position(), "B04 #1");
        assertEquals(start, two.position());
        two.asEntity().onHit(DamageSource.of(DamageKind.HAZARD, 99), session.game());
        assertEquals(3, one.lives());
        assertEquals(2, two.lives());
    }

    @Test
    void bothPlayersPlaceBombsWithTheirOwnCapacity() {
        game.execute(new Commands.PlaceBomb(1));
        game.execute(new Commands.PlaceBomb(2));
        assertEquals(2, game.bombs().size(), "B04 #3");
        assertEquals(1, first.activeBombs());
        assertEquals(1, second.activeBombs());
    }

    @Test
    void aPowerUpHelpsOnlyThePlayerWhoTookIt() {
        game.spawn(new PowerUp(second.position(), PowerUpType.BOMB_UP));
        game.tick(0.01);
        assertEquals(1, first.bombCapacity(), "B04 #4");
        assertEquals(2, second.bombCapacity());
    }

    @Test
    void oneExplosionHitsBothPlayersIncludingTheOwner() {
        game.execute(new Commands.PlaceBomb(1)); // player 2 stands one tile below
        for (int i = 0; i < 31; i++) {
            game.tick(0.1);
        }
        assertEquals(2, first.lives(), "B04 #6: the owner");
        assertEquals(2, second.lives(), "B04 #6: the other player");
    }

    @Test
    void scoreAndTimerAreShared() {
        StubEnemy enemy = StubEnemy.normal(new Position(4, 1));
        game.spawn(enemy);
        game.damageAt(enemy.position(), DamageSource.of(DamageKind.EXPLOSION, game.nextActivationId()));
        assertEquals(Rules.SCORE_NORMAL_ENEMY, game.score(), "B04 #5");
        game.tick(1.0);
        assertEquals(299, game.timer());
    }

    @Test
    void theGameIsLostOnlyWhenBothAreOut() {
        kill(first);
        game.tick(0.1);
        assertEquals(GameState.PLAYING, game.gameState(), "B04 #7");
        kill(second);
        game.tick(0.1);
        assertEquals(GameState.LOSE, game.gameState());
    }

    @Test
    void aPlayerWithoutLivesCannotAct() {
        kill(first);
        Position before = first.position();
        game.execute(new Commands.Move(1, Direction.RIGHT));
        game.execute(new Commands.PlaceBomb(1));
        assertEquals(before, first.position());
        assertTrue(game.bombs().isEmpty());
    }

    @Test
    void oneActivePlayerOnTheExitWinsAfterTheBossFell() {
        StubEnemy boss = StubEnemy.boss(new Position(4, 2));
        game.spawn(boss);
        game.spawn(StubEnemy.normal(new Position(5, 2)));
        kill(first);
        walkSecondToTheExit();
        assertEquals(GameState.PLAYING, game.gameState(), "the boss is still alive");
        boss.deactivate();
        game.tick(0.1);
        assertEquals(GameState.WIN, game.gameState(), "B04 #8");
    }

    private void walkSecondToTheExit() {
        game.execute(new Commands.Move(2, Direction.UP));
        for (int i = 0; i < 5; i++) {
            game.tick(0.3);
            game.execute(new Commands.Move(2, Direction.RIGHT));
        }
        assertEquals(game.exitPosition(), second.position());
        game.tick(0.1);
    }

    private void kill(PlayerAgent player) {
        while (!player.isOutOfLives()) {
            player.asEntity().onHit(DamageSource.of(DamageKind.HAZARD, game.nextActivationId()), game);
            player.asEntity().update(2.0, game);
        }
        assertFalse(player.asEntity().isActive());
    }

    @Test
    void howToPlayListsBothKeymapsWithinTheTerminal() {
        GameSession session = new GameSession(new GameInitializer(Wiring.defaultModules(), 1, 2),
                TestSupport.config().keyBindings(), TestSupport.WHITE_GLACIER);
        session.handle(InputEvent.of('2'));
        GameSnapshot s = session.snapshot();
        assertTrue(s.lines().stream().anyMatch(l -> l.contains("Place bomb") && l.contains("SPACE") && l.contains("ENTER")));
        assertTrue(s.lines().stream().anyMatch(l -> l.contains("Detonate") && l.endsWith("0")));
        assertTrue(s.lines().size() <= 20, "26 terminal rows minus title and hints: " + s.lines().size());
    }
}
