package nangorblast.enemy;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.function.Predicate;

import nangorblast.core.Direction;
import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;

/**
 * Patrols until a player comes within its detection range ({@link #DETECTION_RANGE} tiles by
 * default), then walks toward that player along the shortest open path (F05.2 #2 to #5). When
 * the player leaves the range, the enemy walks back to the nearest tile of its patrol path and
 * patrols again.
 */
public class ChaseBehavior implements EnemyBehavior {

    /** Detection range in tiles, counted along rows and columns (F05.2 #4). */
    public static final int DETECTION_RANGE = 3;
    /** A range that covers the whole map, for enemies that always chase (Hatchlings). */
    public static final int UNLIMITED_RANGE = Integer.MAX_VALUE;

    private final PatrolBehavior patrol;
    private final int detectionRange;
    private ChaseState state = ChaseState.PATROL;

    public ChaseBehavior(PatrolBehavior patrol) {
        this(patrol, DETECTION_RANGE);
    }

    public ChaseBehavior(PatrolBehavior patrol, int detectionRange) {
        this.patrol = Objects.requireNonNull(patrol, "patrol");
        if (detectionRange < 0) {
            throw new IllegalArgumentException("detectionRange must not be negative: " + detectionRange);
        }
        this.detectionRange = detectionRange;
    }

    @Override
    public Optional<Direction> nextMove(Enemy enemy, GameWorld world) {
        Optional<Position> target = nearestPlayerInRange(enemy.position(), world, detectionRange);
        state = target.isPresent() ? ChaseState.CHASE : ChaseState.PATROL;
        if (target.isPresent()) {
            Position goal = target.get();
            return firstStepTo(enemy, world, goal::equals);
        }
        if (patrol.path().contains(enemy.position())) {
            return patrol.nextMove(enemy, world);
        }
        return firstStepTo(enemy, world, patrol.path()::contains); // walk back to the path (F05.2 #5)
    }

    private static Optional<Position> nearestPlayerInRange(Position from, GameWorld world, int range) {
        Position best = null;
        for (PlayerAgent player : world.players()) {
            if (player.isOutOfLives() || !player.asEntity().isActive()) {
                continue;
            }
            int distance = from.manhattan(player.position());
            if (distance <= range && (best == null || distance < from.manhattan(best))) {
                best = player.position();
            }
        }
        return Optional.ofNullable(best);
    }

    /**
     * The first step of the shortest path to a tile that satisfies {@code isGoal}, found by a
     * breadth-first search over tiles the enemy can enter. A goal tile may hold the player.
     */
    static Optional<Direction> firstStepTo(Enemy enemy, GameWorld world, Predicate<Position> isGoal) {
        Position start = enemy.position();
        Map<Position, Direction> firstStep = new HashMap<>();
        Queue<Position> queue = new ArrayDeque<>(List.of(start));
        firstStep.put(start, null);
        while (!queue.isEmpty()) {
            Position p = queue.poll();
            if (!p.equals(start) && isGoal.test(p)) {
                return Optional.of(firstStep.get(p));
            }
            for (Direction d : Direction.values()) {
                Position next = p.translate(d);
                if (firstStep.containsKey(next) || !world.inBounds(next)) {
                    continue;
                }
                boolean open = isGoal.test(next) ? world.isWalkable(next) : !world.isBlocked(next, enemy);
                if (open) {
                    firstStep.put(next, p.equals(start) ? d : firstStep.get(p));
                    queue.add(next);
                }
            }
        }
        return Optional.empty();
    }

    public int detectionRange() {
        return detectionRange;
    }

    public ChaseState state() {
        return state;
    }

    public PatrolBehavior patrol() {
        return patrol;
    }
}
