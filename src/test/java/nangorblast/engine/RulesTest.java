package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import nangorblast.core.EventBus;
import nangorblast.core.InvalidConfigException;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.event.Events;

/** Score (F08), timer (F00.2 #6), and configuration. */
class RulesTest {

    @Test
    void scoreAddsEnemyValuesAndTheWinBonusOnce() {
        EventBus bus = new EventBus();
        ScoreKeeper score = new ScoreKeeper(bus);
        assertEquals(0, score.score(), "F08.1 #1");
        bus.publish(new Events.EnemyDefeated(new Position(1, 1), Rules.SCORE_NORMAL_ENEMY, false));
        bus.publish(new Events.EnemyDefeated(new Position(2, 1), Rules.SCORE_BOSS, true));
        assertEquals(600, score.score());
        score.applyWinBonus(2, 120);
        assertEquals(600 + 200 + 1200, score.score());
        score.applyWinBonus(2, 120);
        assertEquals(2000, score.score(), "bonus applied only once");
    }

    @Test
    void timerRoundsUpAndNeverGoesNegative() {
        GameTimer timer = new GameTimer(300);
        timer.advance(0.4);
        assertEquals(300, timer.secondsLeft());
        timer.advance(0.6);
        assertEquals(299, timer.secondsLeft());
        assertFalse(timer.isExpired());
        timer.advance(1000);
        assertEquals(0, timer.secondsLeft());
        assertTrue(timer.isExpired());
    }

    @Test
    void timerAccumulatesTicksWithinOneTick() {
        GameTimer timer = new GameTimer(1);
        for (int i = 0; i < 30; i++) {
            timer.advance(1.0 / 30);
        }
        assertTrue(timer.isExpired() || timer.remaining() < 1e-9, "30 ticks of 1/30 s make 1 s");
    }

    @Test
    void projectConfigLoads() {
        GameConfig config = TestSupport.config();
        assertEquals(30, config.tickRate());
        assertEquals(1, config.playerCount());
        assertTrue(config.mapFile().endsWith(Path.of("config", "white-glacier.map")));
    }

    @Test
    void badConfigValuesAreRejected() {
        Properties props = validProps();
        props.setProperty("tick.rate", "abc");
        assertThrows(InvalidConfigException.class, () -> GameConfig.fromProperties(props, null));

        Properties outOfRange = validProps();
        outOfRange.setProperty("players", "3");
        assertThrows(InvalidConfigException.class, () -> GameConfig.fromProperties(outOfRange, null));

        Properties missing = validProps();
        missing.remove("map.file");
        assertThrows(InvalidConfigException.class, () -> GameConfig.fromProperties(missing, null));
    }

    @Test
    void missingConfigFileIsReported() {
        assertThrows(InvalidConfigException.class, () -> GameConfig.load(Path.of("config", "nope.properties")));
    }

    static Properties validProps() {
        Properties props = new Properties();
        props.setProperty("tick.rate", "30");
        props.setProperty("render.fps", "20");
        props.setProperty("map.file", "config/white-glacier.map");
        props.setProperty("players", "1");
        props.setProperty("random.seed", "0");
        String[][] keys = {
            {"move_up", "w"}, {"move_down", "s"}, {"move_left", "a"}, {"move_right", "d"},
            {"place_bomb", "b"}, {"select_normal", "n"}, {"select_pumped", "e"}, {"select_remote", "r"},
            {"detonate", "q"}, {"pause", "p"},
        };
        for (String[] k : keys) {
            props.setProperty("keys.p1." + k[0], k[1]);
        }
        return props;
    }
}
