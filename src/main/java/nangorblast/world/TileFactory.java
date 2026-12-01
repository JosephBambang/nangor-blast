package nangorblast.world;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import nangorblast.core.Position;
import nangorblast.core.Tile;

/**
 * Creates the tile for a map symbol (Factory pattern, legend F07.2). Symbols that stand for
 * something on top of a tile (spawns and power-ups) are handled by {@link TextMapLoader}.
 */
public final class TileFactory {

    public static final char FLOOR = '.';
    public static final char WALL = '#';
    public static final char DESTRUCTIBLE = 'D';
    public static final char REINFORCED = 'R';
    public static final char ICE = 'I';
    public static final char EXIT = 'X';

    private final Map<Character, Function<Position, Tile>> symbols = Map.of(
            FLOOR, p -> new FloorTile(),
            WALL, IndestructibleBlock::new,
            DESTRUCTIBLE, DestructibleBlock::new,
            REINFORCED, ReinforcedBlock::new,
            ICE, p -> new IceTile(),
            EXIT, p -> new ExitTile());

    /** A new tile for {@code symbol}, or empty if the symbol is not a tile. */
    public Optional<Tile> fromSymbol(char symbol, Position position) {
        return Optional.ofNullable(symbols.get(symbol)).map(maker -> maker.apply(position));
    }
}
