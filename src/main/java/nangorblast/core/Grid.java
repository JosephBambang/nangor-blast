package nangorblast.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * A fixed-size two-dimensional grid of cells.
 *
 * @param <T> the cell type, for example {@link Tile}
 */
public final class Grid<T> {

    private final int width;
    private final int height;
    private final List<T> cells;

    private Grid(int width, int height, List<T> cells) {
        this.width = width;
        this.height = height;
        this.cells = cells;
    }

    /** Creates a grid whose every cell is computed from its position. */
    public static <T> Grid<T> of(int width, int height, Function<Position, ? extends T> cellAt) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Grid size must be positive: " + width + "x" + height);
        }
        List<T> cells = new ArrayList<>(width * height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                cells.add(Objects.requireNonNull(cellAt.apply(new Position(x, y)), "cell"));
            }
        }
        return new Grid<>(width, height, cells);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean inBounds(Position p) {
        return p.x() >= 0 && p.y() >= 0 && p.x() < width && p.y() < height;
    }

    public T get(Position p) {
        return cells.get(index(p));
    }

    public void set(Position p, T value) {
        cells.set(index(p), Objects.requireNonNull(value, "value"));
    }

    /** The in-bounds positions next to {@code p} in the four directions. */
    public List<Position> neighbors(Position p) {
        List<Position> result = new ArrayList<>(4);
        for (Direction d : Direction.values()) {
            Position n = p.translate(d);
            if (inBounds(n)) {
                result.add(n);
            }
        }
        return result;
    }

    /** Every position, row by row from the top-left. */
    public List<Position> positions() {
        List<Position> result = new ArrayList<>(width * height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                result.add(new Position(x, y));
            }
        }
        return Collections.unmodifiableList(result);
    }

    /** A new grid with the same cells; the cells themselves are not copied. */
    public Grid<T> copy() {
        return new Grid<>(width, height, new ArrayList<>(cells));
    }

    private int index(Position p) {
        if (!inBounds(p)) {
            throw new IndexOutOfBoundsException("Position " + p + " is outside " + width + "x" + height);
        }
        return p.y() * width + p.x();
    }
}
