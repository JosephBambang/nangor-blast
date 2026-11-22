package nangorblast.engine;

import java.util.List;
import java.util.Optional;

import nangorblast.core.Entity;
import nangorblast.core.GameState;
import nangorblast.core.Hostile;
import nangorblast.core.PlayerAgent;

/** The game-over check run after every tick (F09.4). */
final class EndCondition {

    private EndCondition() {
    }

    /** {@code WIN} or {@code LOSE} if the game has ended, else empty. */
    static Optional<GameState> evaluate(Game game) {
        List<PlayerAgent> players = game.players();
        // F01.2.2 #5, F09.4 #2, B04 #7: every player is out of lives.
        if (players.stream().allMatch(PlayerAgent::isOutOfLives)) {
            return Optional.of(GameState.LOSE);
        }
        // F09.4 #2: the timer reached 0.
        if (game.gameTimer().isExpired()) {
            return Optional.of(GameState.LOSE);
        }
        // F09.4 #1: every enemy and the boss defeated, and a player on the exit.
        if (enemiesCleared(game, players.size() > 1) && playerOnExit(game)) {
            return Optional.of(GameState.WIN);
        }
        return Optional.empty();
    }

    /**
     * Single player: every enemy that is {@link Hostile#requiredForWin()} is gone.
     * Co-op (B04 #8): only bosses must be defeated.
     */
    private static boolean enemiesCleared(Game game, boolean coop) {
        for (Entity e : game.enemies()) {
            Optional<Hostile> hostile = e.asHostile();
            if (hostile.isPresent() && hostile.get().requiredForWin() && (!coop || hostile.get().isBoss())) {
                return false;
            }
        }
        return true;
    }

    private static boolean playerOnExit(Game game) {
        return game.players().stream()
                .anyMatch(p -> !p.isOutOfLives() && p.position().equals(game.exitPosition()));
    }
}
