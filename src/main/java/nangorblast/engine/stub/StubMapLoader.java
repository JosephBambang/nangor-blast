package nangorblast.engine.stub;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Grid;
import nangorblast.core.MapData;
import nangorblast.core.MapLoadException;
import nangorblast.core.MapLoader;
import nangorblast.core.Position;
import nangorblast.core.Tile;

/**
 * Placeholder map loader until W-01. Reads one line per row using the F07.2 legend symbols
 * {@code # D R . I X P E B}; spawn symbols stand on floor.
 */
public final class StubMapLoader implements MapLoader {

    @Override
    public MapData load(Path file) throws MapLoadException {
        List<String> rows;
        try {
            rows = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                    .map(String::stripTrailing)
                    .filter(line -> !line.isEmpty())
                    .toList();
        } catch (IOException e) {
            throw new MapLoadException("Cannot read map " + file + ": " + e.getMessage(), e);
        }
        if (rows.isEmpty()) {
            throw new MapLoadException("Map " + file + " is empty");
        }
        int width = rows.get(0).length();
        for (int y = 0; y < rows.size(); y++) {
            if (rows.get(y).length() != width) {
                throw new MapLoadException("Row " + (y + 1) + " has " + rows.get(y).length()
                        + " tiles; expected " + width);
            }
        }

        Tile[][] tiles = new Tile[rows.size()][width];
        Position player = null;
        Position boss = null;
        Position exit = null;
        List<Position> enemies = new ArrayList<>();
        for (int y = 0; y < rows.size(); y++) {
            for (int x = 0; x < width; x++) {
                char symbol = rows.get(y).charAt(x);
                Position p = new Position(x, y);
                tiles[y][x] = switch (symbol) {
                    case '#' -> StubTile.WALL;
                    case 'D' -> StubTile.DESTRUCTIBLE;
                    case 'R' -> StubTile.REINFORCED;
                    case 'I' -> StubTile.ICE;
                    case '.' -> StubTile.FLOOR;
                    case 'X' -> {
                        exit = requireUnique(exit, p, "exit", file);
                        yield StubTile.EXIT;
                    }
                    case 'P' -> {
                        player = requireUnique(player, p, "player spawn", file);
                        yield StubTile.FLOOR;
                    }
                    case 'B' -> {
                        boss = requireUnique(boss, p, "boss spawn", file);
                        yield StubTile.FLOOR;
                    }
                    case 'E' -> {
                        enemies.add(p);
                        yield StubTile.FLOOR;
                    }
                    default -> throw new MapLoadException("Unknown symbol '" + symbol + "' at row " + (y + 1)
                            + ", column " + (x + 1) + " of " + file);
                };
            }
        }
        if (player == null || boss == null || exit == null) {
            throw new MapLoadException("Map " + file + " needs one P, one B, and one X");
        }
        Grid<Tile> grid = Grid.of(width, rows.size(), p -> tiles[p.y()][p.x()]);
        return new MapData(displayName(file), grid, player, enemies, boss, exit, List.of());
    }

    private static Position requireUnique(Position existing, Position found, String what, Path file)
            throws MapLoadException {
        if (existing != null) {
            throw new MapLoadException("Map " + file + " has more than one " + what + ": " + existing + " and " + found);
        }
        return found;
    }

    private static String displayName(Path file) {
        String name = file.getFileName().toString().replaceFirst("\\.map$", "").replace('-', ' ');
        StringBuilder out = new StringBuilder();
        for (String word : name.split(" ")) {
            if (!word.isEmpty()) {
                out.append(out.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return out.toString();
    }
}
