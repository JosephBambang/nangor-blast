package nangorblast.enemy;

import java.util.List;
import java.util.Optional;

import nangorblast.core.GameWorld;
import nangorblast.core.Position;

/**
 * One boss attack (Strategy pattern). {@link BossEnemy} runs every attack through the same
 * cycle, so an attack only says when it can be used, which tiles it hits, how long it lasts,
 * and what it does when it becomes active.
 */
public interface AttackPattern {

    /** Whether the boss may pick this attack now, given its range and the player's position (F05.3.1 rule 2). */
    boolean canUse(BossEnemy boss, GameWorld world);

    /**
     * Called once when the warning starts, after the boss has turned to face the player. The
     * attack fixes its target here; target and direction do not change until it ends (rule 5).
     */
    default void aim(BossEnemy boss, GameWorld world) {
    }

    /** The tiles that show the warning and that damage the player while the attack is active. */
    List<Position> targetTiles(BossEnemy boss, GameWorld world);

    /** How long the attack stays active, in seconds, in the given phase. */
    double duration(int phase);

    /** Whether the boss is vulnerable during the first 4 seconds of the cooldown that follows. */
    boolean makesVulnerable();

    /** What the attack does when its warning ends, for example moving the boss or summoning enemies. */
    default void execute(BossEnemy boss, GameWorld world) {
    }

    /** An attack that starts right after this one, skipping the cooldown, or empty for none. */
    default Optional<AttackPattern> followUp(BossEnemy boss, GameWorld world) {
        return Optional.empty();
    }

    /** Short name for logs and the HUD. */
    default String name() {
        return getClass().getSimpleName();
    }
}
