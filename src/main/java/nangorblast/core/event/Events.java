package nangorblast.core.event;

import nangorblast.core.DamageKind;
import nangorblast.core.GameEvent;
import nangorblast.core.Position;

/**
 * The game events. Publishers: bomb stream (bombs), world stream (blocks, power-ups), enemy
 * stream (enemies, boss), player stream (damage, respawn), engine (game flow).
 * Subscribers include the score keeper and the event logger.
 */
public final class Events {

    private Events() {
    }

    public record BombPlaced(Position position, int ownerId) implements GameEvent {
    }

    public record BombExploded(Position position, int ownerId) implements GameEvent {
    }

    public record BlockDestroyed(Position position) implements GameEvent {
    }

    /** An enemy or boss was defeated; {@code scoreValue} is added to the score (F08.1). */
    public record EnemyDefeated(Position position, int scoreValue, boolean boss) implements GameEvent {
    }

    public record PlayerDamaged(int playerId, int livesLeft, DamageKind cause) implements GameEvent {
    }

    public record PlayerRespawned(int playerId, Position position) implements GameEvent {
    }

    public record PowerUpCollected(int playerId, String powerUp, Position position) implements GameEvent {
    }

    public record BossPhaseChanged(int phase) implements GameEvent {
    }

    /** Published by the engine when the game reaches {@code WIN} or {@code LOSE}. */
    public record GameEnded(boolean won, int finalScore) implements GameEvent {
    }
}
