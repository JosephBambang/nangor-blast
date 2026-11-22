package nangorblast.engine;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.EventBus;
import nangorblast.core.Rules;
import nangorblast.core.event.Events;

/**
 * Score rules (F08.1). Listens for {@code EnemyDefeated} instead of being called by the enemy
 * stream, so enemies do not depend on the engine (Observer pattern).
 */
public final class ScoreKeeper {

    private static final Logger LOG = LoggerFactory.getLogger(ScoreKeeper.class);

    private int score;
    private boolean bonusApplied;

    /** F08.1 #1: the score starts at 0. */
    public ScoreKeeper(EventBus events) {
        events.subscribe(Events.EnemyDefeated.class, this::onEnemyDefeated);
    }

    public int score() {
        return score;
    }

    /** F08.1 #2 and table: 100 per Normal Enemy, 500 per boss, carried as the enemy's {@code scoreValue}. */
    private void onEnemyDefeated(Events.EnemyDefeated event) {
        score += Math.max(0, event.scoreValue());
        LOG.info("Enemy defeated at {} (+{}), score {}", event.position(), event.scoreValue(), score);
    }

    /** F08.1 #5: 100 per remaining life and 10 per remaining second, only on WIN and only once. */
    public void applyWinBonus(int livesLeft, int secondsLeft) {
        if (bonusApplied) {
            return;
        }
        bonusApplied = true;
        int bonus = Math.max(0, livesLeft) * Rules.SCORE_PER_LIFE + Math.max(0, secondsLeft) * Rules.SCORE_PER_SECOND;
        score += bonus;
        LOG.info("Win bonus +{} ({} lives, {} s), final score {}", bonus, livesLeft, secondsLeft, score);
    }
}
