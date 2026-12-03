package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Difficulty;
import nangorblast.core.Direction;
import nangorblast.core.EntityKind;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.Screen;
import nangorblast.core.GameState;
import nangorblast.core.Hostile;
import nangorblast.core.InputEvent;
import nangorblast.core.InputEvent.Key;
import nangorblast.core.MapData;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.engine.stub.StubEnemy;
import nangorblast.input.Commands;
import nangorblast.player.DefaultPlayerFactory;

/** Choosing a mode and what each mode changes in the game (BXX creativity bonus). */
class DifficultyFlowTest {

    private GameSession session;

    @BeforeEach
    void setUp() {
        session = new GameSession(new GameInitializer(Wiring.defaultModules(), 1, 1), TestSupport.config().keyBindings(),
                TestSupport.WHITE_GLACIER);
    }

    @Test
    void startGameAsksForTheModeWithHardHighlighted() {
        press('1');
        GameSnapshot s = session.snapshot();
        assertEquals(Screen.MAIN_MENU, s.screen(), "drawn like the main menu");
        assertEquals(GameState.MENU, s.state());
        assertEquals(List.of("Creative", "Easy", "Medium", "Hard"), s.menuOptions());
        assertEquals(3, s.selectedOption());
        assertEquals("SELECT MODE", s.menuTitle());
    }

    @Test
    void enterRightAfterStartGamePlaysTheSpecGame() {
        press('1');
        press(Key.ENTER);
        GameSnapshot s = session.snapshot();
        assertEquals(GameState.PLAYING, s.state());
        assertEquals(Difficulty.HARD, s.difficulty());
        assertEquals(Rules.START_TIMER_SECONDS, s.timeLeft());
        assertEquals(8, mantisHealth());
    }

    @Test
    void easyAndMediumWeakenMantis() {
        press('1');
        press('2');
        assertEquals(Difficulty.EASY, session.snapshot().difficulty());
        assertEquals(4, mantisHealth());
        press('p');
        press('3'); // Main Menu
        press('1');
        press('3');
        assertEquals(Difficulty.MEDIUM, session.snapshot().difficulty());
        assertEquals(6, mantisHealth());
    }

    @Test
    void escapeReturnsToTheMainMenu() {
        press('1');
        press(Key.ESCAPE);
        assertEquals(List.of("Start Game", "How to Play", "Map Maker", "Exit"), session.snapshot().menuOptions());
    }

    @Test
    void anInvalidKeyShowsAnErrorAndKeepsTheModeMenu() {
        press('1');
        press('9');
        assertTrue(session.snapshot().messageIsError(), "F09.1.2 #6");
        assertEquals("SELECT MODE", session.snapshot().menuTitle());
    }

    @Test
    void restartAndPlayAgainKeepTheModeAndTheMainMenuForgetsIt() {
        press('1');
        press('1'); // Creative
        press('p');
        press('2'); // Restart
        assertEquals(Difficulty.CREATIVE, session.snapshot().difficulty(), "restart");
        press('p');
        press('3'); // Main Menu
        press('1');
        assertEquals(3, session.snapshot().selectedOption(), "Hard again");
    }

    @Test
    void creativeHasNoTimeLimit() {
        press('1');
        press('1');
        for (int i = 0; i < 400; i++) {
            session.tick(1.0);
        }
        GameSnapshot s = session.snapshot();
        assertEquals(GameState.PLAYING, s.state(), "never LOSE on time");
        assertEquals(Rules.START_TIMER_SECONDS, s.timeLeft());
    }

    @Test
    void creativePlayersAreUntouchableEvenInCoop() {
        GameSession coop = new GameSession(new GameInitializer(Wiring.defaultModules(), 1, 2),
                TestSupport.config().keyBindings(), TestSupport.WHITE_GLACIER);
        coop.handle(InputEvent.of('1'));
        coop.handle(InputEvent.of('1'));
        Game game = coop.game();
        game.players().forEach(p -> p.asEntity().onHit(DamageSource.of(DamageKind.EXPLOSION, 77), game));
        game.players().forEach(p -> assertEquals(Rules.START_LIVES, p.lives()));
    }

    @Test
    void creativeWinsWithoutTheBonus() {
        Game game = room(Difficulty.CREATIVE);
        game.tick(30);
        walkToTheExit(game);
        assertEquals(GameState.WIN, game.gameState());
        assertEquals(Rules.SCORE_NORMAL_ENEMY, game.score(), "enemy points only");
    }

    @Test
    void timedModesStillGetTheBonus() {
        Game game = room(Difficulty.EASY);
        walkToTheExit(game);
        assertEquals(GameState.WIN, game.gameState());
        assertTrue(game.score() > Rules.SCORE_NORMAL_ENEMY + Rules.START_LIVES * Rules.SCORE_PER_LIFE, "F08.1 #5");
    }

    @Test
    void theMapMakerAsksForTheModeAndEscapeGoesBack(@TempDir Path dir) throws Exception {
        Path map = Files.copy(TestSupport.WHITE_GLACIER, dir.resolve("white-glacier.map"));
        GameSession maker = new GameSession(new GameInitializer(Wiring.defaultModules(), 1, 1),
                TestSupport.config().keyBindings(), map);
        maker.handle(InputEvent.of('3'));
        maker.handle(InputEvent.of('p'));
        assertEquals("SELECT MODE", maker.snapshot().menuTitle());
        maker.handle(InputEvent.of(Key.ESCAPE));
        assertEquals(Screen.MAP_EDITOR, maker.snapshot().screen());
        maker.handle(InputEvent.of('p'));
        maker.handle(InputEvent.of('2'));
        assertEquals(GameState.PLAYING, maker.snapshot().state());
        assertEquals(Difficulty.EASY, maker.snapshot().difficulty());
    }

    /** A room with one enemy that is already defeated, so walking right to the exit wins. */
    private static Game room(Difficulty difficulty) {
        MapData map = TestSupport.map("#######", "#P...X#", "#######");
        Game game = new Game(map, new Random(1), Rules.START_TIMER_SECONDS, difficulty);
        game.addPlayer(new DefaultPlayerFactory(difficulty).createPlayer(1, map.playerSpawn()));
        game.setGameState(GameState.PLAYING);
        StubEnemy enemy = StubEnemy.normal(new Position(3, 1));
        game.spawn(enemy);
        game.damageAt(enemy.position(), DamageSource.of(DamageKind.EXPLOSION, game.nextActivationId()));
        return game;
    }

    private static void walkToTheExit(Game game) {
        for (int i = 0; i < 6 && !game.gameState().isOver(); i++) {
            game.execute(new Commands.Move(1, Direction.RIGHT));
            game.tick(0.3);
        }
    }

    private int mantisHealth() {
        return session.game().entities(EntityKind.BOSS).get(0).asHostile().map(Hostile::maxHealth).orElseThrow();
    }

    private void press(char c) {
        session.handle(InputEvent.of(c));
    }

    private void press(Key key) {
        session.handle(InputEvent.of(key));
    }
}
