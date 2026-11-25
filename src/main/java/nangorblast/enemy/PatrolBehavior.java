package nangorblast.enemy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import nangorblast.core.Direction;
import nangorblast.core.GameWorld;
import nangorblast.core.Grid;
import nangorblast.core.Position;
import nangorblast.core.Tile;

/**
 * Walks back and forth along a fixed path (F05.2 #1). The path is a list of adjacent tiles;
 * at either end, or when something blocks the next tile, the enemy turns around.
 */
public class PatrolBehavior implements EnemyBehavior {

    private final List<Position> path;
    private int index;
    private int step = 1;

    public PatrolBehavior(List<Position> path) {
        if (path.isEmpty()) {
            throw new IllegalArgumentException("patrol path is empty");
        }
        for (int i = 1; i < path.size(); i++) {
            if (path.get(i - 1).manhattan(path.get(i)) != 1) {
                throw new IllegalArgumentException("patrol path tiles must be adjacent: " + path);
            }
        }
        this.path = List.copyOf(path);
    }

    /**
     * The longest straight line of walkable tiles through {@code spawn}, horizontal or
     * vertical (horizontal on a tie). This is how each enemy's path is defined from the map.
     */
    public static PatrolBehavior alongLongestLine(Position spawn, Grid<Tile> tiles) {
        List<Position> horizontal = line(spawn, tiles, Direction.LEFT, Direction.RIGHT);
        List<Position> vertical = line(spawn, tiles, Direction.UP, Direction.DOWN);
        PatrolBehavior patrol = new PatrolBehavior(vertical.size() > horizontal.size() ? vertical : horizontal);
        patrol.index = patrol.path.indexOf(spawn);
        return patrol;
    }

    private static List<Position> line(Position spawn, Grid<Tile> tiles, Direction back, Direction forward) {
        Position start = spawn;
        while (walkable(start.translate(back), tiles)) {
            start = start.translate(back);
        }
        List<Position> line = new ArrayList<>();
        for (Position p = start; walkable(p, tiles); p = p.translate(forward)) {
            line.add(p);
        }
        return line;
    }

    private static boolean walkable(Position p, Grid<Tile> tiles) {
        return tiles.inBounds(p) && tiles.get(p).isWalkable();
    }

    @Override
    public Optional<Direction> nextMove(Enemy enemy, GameWorld world) {
        if (path.size() < 2) {
            return Optional.empty();
        }
        int here = path.indexOf(enemy.position());
        if (here < 0) {
            return Optional.empty(); // off the path; E-02 walks the enemy back first
        }
        index = here;
        if (index + step < 0 || index + step >= path.size()) {
            step = -step; // end of the path
        }
        Position next = path.get(index + step);
        if (world.isBlocked(next, enemy)) {
            step = -step; // a bomb, block, or another enemy is in the way
            return Optional.empty();
        }
        return Optional.of(directionBetween(enemy.position(), next));
    }

    /** The direction from {@code from} to the adjacent tile {@code to}. */
    static Direction directionBetween(Position from, Position to) {
        for (Direction d : Direction.values()) {
            if (from.translate(d).equals(to)) {
                return d;
            }
        }
        throw new IllegalArgumentException(from + " and " + to + " are not adjacent");
    }

    public List<Position> path() {
        return path;
    }
}
