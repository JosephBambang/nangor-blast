package nangorblast.core;

/**
 * A tile coordinate on the map grid. {@code x} is the column and {@code y} the row, both
 * 0-based from the top-left corner (the spec tables count from 1).
 */
public record Position(int x, int y) {

    public Position translate(Direction direction) {
        return translate(direction, 1);
    }

    public Position translate(Direction direction, int steps) {
        return new Position(x + direction.dx() * steps, y + direction.dy() * steps);
    }

    /** Distance in steps along rows and columns. */
    public int manhattan(Position other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }

    /** Distance counting a diagonal step as one; used for square areas such as 3 x 3. */
    public int chebyshev(Position other) {
        return Math.max(Math.abs(x - other.x), Math.abs(y - other.y));
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + ")";
    }
}
