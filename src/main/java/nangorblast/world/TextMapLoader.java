package nangorblast.world;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import nangorblast.core.Entity;
import nangorblast.core.Grid;
import nangorblast.core.MapData;
import nangorblast.core.MapLoadException;
import nangorblast.core.MapLoader;
import nangorblast.core.Position;
import nangorblast.core.Tile;

/**
 * Reads a map file with one text line per row and the F07.2 symbols {@code # D R . I X} for
 * tiles, {@code P E B} for spawns, and {@code + f s r h} for power-ups; spawns and power-ups
 * stand on floor. Whether the map can be played is decided by {@link MapRulesValidator}.
 */
public final class TextMapLoader implements MapLoader {

    public static final char PLAYER = 'P';
    public static final char ENEMY = 'E';
    public static final char BOSS = 'B';

    private static final String MAP_SUFFIX = ".map";
    /** Written by some Windows editors at the start of a UTF-8 file. */
    private static final String BYTE_ORDER_MARK = "﻿";

    private final TileFactory tileFactory = new TileFactory();

    @Override
    public MapData load(Path file) throws MapLoadException {
        return parse(displayName(file), readRows(file));
    }

    /** The rows of {@code file} without empty lines; every row has the same width. */
    public List<String> readRows(Path file) throws MapLoadException {
        List<String> rows;
        try {
            rows = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                    .map(line -> line.replace(BYTE_ORDER_MARK, "").stripTrailing())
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
        return rows;
    }

    /** Turns rows of symbols into a map (F00.2 #2); also used by the Map Maker to check a draft. */
    public MapData parse(String name, List<String> rows) throws MapLoadException {
        int width = rows.get(0).length();
        int height = rows.size();
        List<Tile> tiles = new ArrayList<>(width * height);
        List<Position> players = new ArrayList<>();
        List<Position> enemies = new ArrayList<>();
        List<Position> bosses = new ArrayList<>();
        List<Position> exits = new ArrayList<>();
        List<Entity> items = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char symbol = rows.get(y).charAt(x);
                Position p = new Position(x, y);
                switch (symbol) {
                    case PLAYER -> players.add(p);
                    case ENEMY -> enemies.add(p);
                    case BOSS -> bosses.add(p);
                    case TileFactory.EXIT -> exits.add(p);
                    default -> PowerUpType.fromSymbol(symbol).ifPresent(type -> items.add(new PowerUp(p, type)));
                }
                tiles.add(tileFor(symbol, p));
            }
        }
        Position player = only(players, "player spawn P");
        Position boss = only(bosses, "boss spawn B");
        Position exit = only(exits, "exit X");
        Grid<Tile> grid = Grid.of(width, height, p -> tiles.get(p.y() * width + p.x()));
        return new MapData(name, grid, player, enemies, boss, exit, items);
    }

    private Tile tileFor(char symbol, Position p) throws MapLoadException {
        Optional<Tile> tile = tileFactory.fromSymbol(symbol, p);
        if (tile.isPresent()) {
            return tile.get();
        }
        boolean standsOnFloor = symbol == PLAYER || symbol == ENEMY || symbol == BOSS
                || PowerUpType.fromSymbol(symbol).isPresent();
        if (!standsOnFloor) {
            throw new MapLoadException("Unknown symbol '" + symbol + "' at row " + (p.y() + 1)
                    + ", column " + (p.x() + 1));
        }
        return new FloorTile();
    }

    /** The single position of a thing the map needs exactly once (F00.3 #2). */
    private static Position only(List<Position> found, String what) throws MapLoadException {
        if (found.size() != 1) {
            throw new MapLoadException("Map needs exactly one " + what + ", found " + found.size());
        }
        return found.get(0);
    }

    /** {@code white-glacier.map} becomes {@code White Glacier}. */
    static String displayName(Path file) {
        String name = file.getFileName().toString();
        if (name.endsWith(MAP_SUFFIX)) {
            name = name.substring(0, name.length() - MAP_SUFFIX.length());
        }
        StringBuilder out = new StringBuilder();
        for (String word : name.split("[- ]+")) {
            if (!word.isEmpty()) {
                out.append(out.isEmpty() ? "" : " ")
                        .append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return out.toString();
    }
}
