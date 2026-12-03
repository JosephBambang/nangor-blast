package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import nangorblast.core.BombType;
import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.GameWorld;
import nangorblast.core.Hostile;
import nangorblast.core.InputEvent;
import nangorblast.core.MapData;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;
import nangorblast.core.event.Events;
import nangorblast.enemy.Arena;
import nangorblast.enemy.AttackPattern;
import nangorblast.enemy.BossEnemy;
import nangorblast.enemy.Mantis;
import nangorblast.player.DefaultPlayerFactory;
import nangorblast.player.Player;

/** Real streams working together on the real map (I-01, I-02). */
class IntegrationTest {

    private static final double TICK = 1.0 / 30;
    private static final int BOT_GAMES = 10;

    private final Game game = newGame(1);
    private final PlayerAgent player = game.player();

    private static Game newGame(long seed) {
        try {
            return new GameInitializer(Wiring.defaultModules(), seed, 1).newGame(TestSupport.WHITE_GLACIER);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void thePlayerSlidesOverTheIceOfWhiteGlacier() {
        for (int i = 0; i < 3; i++) {
            player.requestMove(Direction.RIGHT, game);
            run(0.3);
        }
        run(0.5);
        assertEquals(new Position(5, 1), player.position(), "F07.3.4: over the Ice Tile (4,1) to the next floor");
    }

    @Test
    void aBombBreaksABlockOfTheMap() {
        Position block = new Position(8, 1);
        assertFalse(game.isWalkable(block));
        bombAt(new Position(7, 1), BombType.NORMAL).detonate(game);
        assertTrue(game.isWalkable(block));
    }

    @Test
    void someBlockOfTheMapAlwaysDropsARemoteDetonator() {
        for (long seed = 1; seed <= 20; seed++) {
            Game g = newGame(seed);
            for (Position p : g.currentMap().tiles().positions()) {
                if (g.tileAt(p).sprite() == SpriteId.DESTRUCTIBLE) {
                    g.destroyBlock(p);
                }
            }
            assertTrue(g.powerUps().stream().anyMatch(e -> e.sprite() == SpriteId.POWERUP_REMOTE), "F06.3 #9");
        }
    }

    @Test
    void aBombKillsAnEnemyForOneHundredPoints() {
        Entity enemy = game.entities(EntityKind.ENEMY).get(0);
        bombAt(enemy.position(), BombType.NORMAL).detonate(game);
        assertFalse(enemy.isActive());
        assertEquals(Rules.SCORE_NORMAL_ENEMY, game.score());
    }

    @Test
    void mantisIsHurtOncePerExplosionAndOnlyWhileVulnerable() {
        for (BombType type : BombType.values()) {
            int expected = type == BombType.PUMPED ? 2 : 1;
            Game arena = arena(true);
            Hostile boss = boss(arena);
            run(arena, 3.2); // delay, warning, attack: now vulnerable
            assertTrue(boss.isVulnerable());
            place(arena, type, new Position(4, 1)).detonate(arena);
            run(arena, 0.6);
            assertEquals(8 - expected, boss.health(), type + " F05.3.1, Aturan Umum Boss 5");

            Game closed = arena(false);
            run(closed, 3.2);
            place(closed, type, new Position(4, 1)).detonate(closed);
            run(closed, 0.6);
            assertEquals(8, boss(closed).health(), type + " F03.2 #5: not vulnerable");
        }
    }

    @Test
    void mantisDiesToRealBombsForFiveHundredPoints() {
        Game arena = arena(true);
        Hostile boss = boss(arena);
        while (boss.health() > 0 && arena.gameState() == GameState.PLAYING) {
            arena.tick(TICK);
            if (boss.isVulnerable() && arena.bombs().isEmpty() && arena.explosions().isEmpty()) {
                place(arena, BombType.PUMPED, new Position(4, 1)).detonate(arena);
            }
            assertEquals(boss.health() <= 4 ? 2 : 1, boss.phase());
        }
        assertEquals(0, boss.health());
        assertEquals(Rules.SCORE_BOSS, arena.score());
        assertTrue(arena.timer() > 0);
    }

    @Test
    void pauseFreezesFusesExplosionsAndInvulnerability() {
        bombAt(new Position(1, 1), BombType.NORMAL);
        run(2.0);
        game.setGameState(GameState.PAUSED);
        run(10);
        game.setGameState(GameState.PLAYING);
        assertEquals(1, game.bombs().size(), "F09.5");
        run(1.1);
        assertTrue(game.bombs().isEmpty());
        assertTrue(player.isInvulnerable());
        game.setGameState(GameState.PAUSED);
        run(10);
        assertTrue(player.isInvulnerable());
        assertEquals(1, game.explosions().size());
    }

    @Test
    void restartResetsThePlayerTheBombsAndTheMap() {
        GameSession session = new GameSession(new GameInitializer(Wiring.defaultModules(), 1, 1),
                TestSupport.config().keyBindings(), TestSupport.WHITE_GLACIER);
        session.handle(InputEvent.of('1'));
        session.handle(InputEvent.of(InputEvent.Key.ENTER)); // Hard
        PlayerAgent before = session.game().player();
        before.increaseBombCapacity();
        before.unlockRemote();
        before.selectBomb(BombType.PUMPED);
        session.handle(InputEvent.of('b'));
        session.tick(1.0);
        session.handle(InputEvent.of('p'));
        session.handle(InputEvent.of('2'));
        PlayerAgent after = session.game().player();
        assertEquals(1, after.bombCapacity(), "F00.4 #2");
        assertFalse(after.isRemoteUnlocked());
        assertEquals(BombType.NORMAL, after.selectedBomb());
        assertTrue(session.game().bombs().isEmpty());
        assertEquals(Rules.START_TIMER_SECONDS, session.game().timer());
    }

    @Test
    void everyStreamIsWired() {
        GameModules modules = Wiring.defaultModules();
        assertEquals("nangorblast.player", modules.playerFactory().apply(nangorblast.core.Difficulty.HARD).getClass().getPackageName());
        assertEquals("nangorblast.world", modules.mapLoader().getClass().getPackageName());
        assertEquals("nangorblast.world", modules.mapValidator().getClass().getPackageName());
        assertEquals("nangorblast.enemy", modules.enemyFactory().apply(nangorblast.core.Difficulty.HARD).getClass().getPackageName());
        assertEquals("nangorblast.editor", modules.mapDesigner().getClass().getPackageName());
        assertEquals(1, modules.systems().size());
    }

    /**
     * From the first tick to WIN with every real stream, within 300 s. The bot gets a new life
     * after every hit, so this checks that the map can be finished and the rules fit together,
     * not that the game is easy; people play it with 3 lives (integration-check row 17).
     */
    @Test
    void aBotPlaysWhiteGlacierToTheWinScreen() {
        Game won = null;
        for (long seed = 1; seed <= BOT_GAMES && won == null; seed++) {
            Game g = newGame(seed);
            g.events().subscribe(Events.PlayerDamaged.class, e -> g.player().addLife());
            GameBot bot = new GameBot(g);
            while (!g.gameState().isOver()) {
                bot.act();
                g.tick(TICK);
            }
            won = g.gameState() == GameState.WIN ? g : null;
        }
        assertNotNull(won, "F07.1 #7: finished within the time");
        assertTrue(won.entities(EntityKind.BOSS).isEmpty(), "F09.4 #1");
        assertTrue(won.enemies().stream().noneMatch(e -> e.asHostile().orElseThrow().requiredForWin()));
        assertEquals(won.exitPosition(), won.player().position());
        assertEquals(5 * 100 + 500 + won.player().lives() * 100 + won.timer() * 10, won.score(), "F08.1");
    }

    private nangorblast.bomb.Bomb bombAt(Position p, BombType type) {
        return place(game, type, p);
    }

    private static nangorblast.bomb.Bomb place(Game g, BombType type, Position p) {
        Player owner = new Player(1, new Position(0, 0), new nangorblast.bomb.BombFactory());
        nangorblast.bomb.Bomb bomb = new nangorblast.bomb.BombFactory().create(type, owner, p);
        g.spawn(bomb);
        return bomb;
    }

    private void run(double seconds) {
        run(game, seconds);
    }

    private static void run(Game g, double seconds) {
        for (int i = 0; i < Math.round(seconds / TICK); i++) {
            g.tick(TICK);
        }
    }

    private static Hostile boss(Game g) {
        return g.entities(EntityKind.BOSS).get(0).asHostile().orElseThrow();
    }

    /** A corridor with a Mantis at (5,1) whose only attack hits nothing, so only timing matters. */
    private static Game arena(boolean vulnerableAfterAttack) {
        MapData map = TestSupport.map("##########", "#P......X#", "##########");
        Game g = new Game(map, new Random(1), 300);
        g.addPlayer(new DefaultPlayerFactory().createPlayer(1, map.playerSpawn()));
        Arena everywhere = new Arena(1, 1, 8, 1);
        g.spawn(new BossEnemy(new Position(5, 1), Mantis.MAX_HEALTH, everywhere,
                List.of(new Harmless(vulnerableAfterAttack))) {
        });
        g.setGameState(GameState.PLAYING);
        return g;
    }

    private record Harmless(boolean makesVulnerable) implements AttackPattern {
        @Override
        public boolean canUse(BossEnemy boss, GameWorld world) {
            return true;
        }

        @Override
        public List<Position> targetTiles(BossEnemy boss, GameWorld world) {
            return List.of();
        }

        @Override
        public double duration(int phase) {
            return 1.0;
        }

        @Override
        public void execute(BossEnemy boss, GameWorld world) {
        }
    }

    @Test
    void contactAndBossAttacksUseTheRealPlayer() {
        player.asEntity().onHit(DamageSource.of(DamageKind.BOSS_ATTACK, game.nextActivationId()), game);
        assertEquals(2, player.lives());
        assertEquals(SpriteId.PLAYER_INVULNERABLE, player.asEntity().sprite());
    }
}
