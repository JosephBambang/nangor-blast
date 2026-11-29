package nangorblast.enemy;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Position;

/**
 * The rectangle the boss fights in (F05.3.1 rule 6, PRD pending #10). The boss never jumps
 * or crawls outside it, and it starts attacking once a player steps inside.
 * Corners are inclusive and 0-based.
 */
public record Arena(int minX, int minY, int maxX, int maxY) {

    public Arena {
        if (minX > maxX || minY > maxY) {
            throw new IllegalArgumentException("empty arena: " + minX + "," + minY + " to " + maxX + "," + maxY);
        }
    }

    /** A square of the given radius around {@code center}, cut to the map size. */
    public static Arena around(Position center, int radius, int mapWidth, int mapHeight) {
        return new Arena(Math.max(0, center.x() - radius), Math.max(0, center.y() - radius),
                Math.min(mapWidth - 1, center.x() + radius), Math.min(mapHeight - 1, center.y() + radius));
    }

    public boolean contains(Position p) {
        return p.x() >= minX && p.x() <= maxX && p.y() >= minY && p.y() <= maxY;
    }

    /** Every position in the rectangle, row by row. */
    public List<Position> positions() {
        List<Position> result = new ArrayList<>();
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                result.add(new Position(x, y));
            }
        }
        return result;
    }
}
