package nangorblast.editor;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import nangorblast.core.Grid;
import nangorblast.core.InvalidMapException;
import nangorblast.core.MapDesigner;
import nangorblast.core.MapLoadException;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;
import nangorblast.world.MapRulesValidator;
import nangorblast.world.PowerUpType;
import nangorblast.world.TextMapLoader;
import nangorblast.world.TileFactory;

/**
 * The draft of the Map Maker (B03): a grid of map symbols. Loading and validation reuse the
 * game's own loader and validator, so a map that passes here also starts there.
 */
public final class MapEditor implements MapDesigner {

    private static final String DRAFT_NAME = "Draft";

    private static final List<Brush> BRUSHES = List.of(
            new Brush(TileFactory.WALL, "Indestructible Block"),
            new Brush(TileFactory.FLOOR, "Floor"),
            new Brush(TileFactory.DESTRUCTIBLE, "Destructible Block"),
            new Brush(TileFactory.REINFORCED, "Reinforced Block"),
            new Brush(TileFactory.ICE, "Ice Tile"),
            new Brush(TextMapLoader.PLAYER, "Player spawn (1)"),
            new Brush(TextMapLoader.ENEMY, "Enemy spawn (5)"),
            new Brush(TextMapLoader.BOSS, "Boss spawn (1)"),
            new Brush(TileFactory.EXIT, "Exit (1)"),
            new Brush(PowerUpType.BOMB_UP.symbol(), "Bomb Up"),
            new Brush(PowerUpType.FIRE_UP.symbol(), "Fire Up"),
            new Brush(PowerUpType.SPEED_UP.symbol(), "Speed Up"),
            new Brush(PowerUpType.REMOTE_DETONATOR.symbol(), "Remote Detonator"),
            new Brush(PowerUpType.HEART.symbol(), "Heart"));

    /** A map has exactly one of each (F00.3 #2), so painting one moves it. */
    private static final Set<Character> UNIQUE = Set.of(TextMapLoader.PLAYER, TextMapLoader.BOSS, TileFactory.EXIT);

    private static final Map<Character, SpriteId> SPAWN_SPRITES = Map.of(
            TextMapLoader.PLAYER, SpriteId.PLAYER,
            TextMapLoader.ENEMY, SpriteId.ENEMY,
            TextMapLoader.BOSS, SpriteId.BOSS);

    private final TextMapLoader loader = new TextMapLoader();
    private final TileFactory tiles = new TileFactory();
    private final MapRulesValidator validator = new MapRulesValidator();
    private final MapWriter writer = new MapWriter();
    private Grid<Character> draft = emptyRoom();

    @Override
    public List<Brush> brushes() {
        return BRUSHES;
    }

    @Override
    public int width() {
        return draft.width();
    }

    @Override
    public int height() {
        return draft.height();
    }

    /** The map symbol painted at {@code p}. */
    public char symbolAt(Position p) {
        return draft.get(p);
    }

    @Override
    public SpriteId spriteAt(Position p) {
        char symbol = draft.get(p);
        Optional<SpriteId> tile = tiles.fromSymbol(symbol, p).map(Tile::sprite);
        return tile.or(() -> PowerUpType.fromSymbol(symbol).map(PowerUpType::sprite))
                .orElseGet(() -> SPAWN_SPRITES.get(symbol));
    }

    @Override
    public void place(Position p, char symbol) {
        if (!isKnown(symbol)) {
            throw new IllegalArgumentException("Unknown map symbol '" + symbol + "'");
        }
        if (!draft.inBounds(p)) {
            throw new IllegalArgumentException("Outside the map: " + p);
        }
        if (UNIQUE.contains(symbol)) {
            for (Position old : draft.positions()) {
                if (draft.get(old) == symbol) {
                    draft.set(old, TileFactory.FLOOR);
                }
            }
        }
        draft.set(p, symbol);
    }

    @Override
    public void clear() {
        draft = emptyRoom();
    }

    @Override
    public List<String> validate() {
        try {
            return validator.problems(loader.parse(DRAFT_NAME, MapWriter.rows(draft)));
        } catch (MapLoadException e) {
            return List.of(e.getMessage());
        }
    }

    @Override
    public void load(Path file) throws MapLoadException {
        List<String> rows = loader.readRows(file);
        if (rows.size() != Rules.MAP_HEIGHT || rows.get(0).length() != Rules.MAP_WIDTH) {
            throw new MapLoadException("Map must be " + Rules.MAP_WIDTH + "x" + Rules.MAP_HEIGHT + " tiles, got "
                    + rows.get(0).length() + "x" + rows.size());
        }
        for (String row : rows) {
            for (char symbol : row.toCharArray()) {
                if (!isKnown(symbol)) {
                    throw new MapLoadException("Unknown symbol '" + symbol + "' in " + file.getFileName());
                }
            }
        }
        draft = Grid.of(Rules.MAP_WIDTH, Rules.MAP_HEIGHT, p -> rows.get(p.y()).charAt(p.x()));
    }

    @Override
    public void save(Path file) throws InvalidMapException, IOException {
        List<String> problems = validate();
        if (!problems.isEmpty()) {
            throw new InvalidMapException(problems.get(0));
        }
        writer.save(draft, file);
    }

    private static boolean isKnown(char symbol) {
        return BRUSHES.stream().anyMatch(b -> b.symbol() == symbol);
    }

    /** Floor inside a wall, the frame every map layout of F07.3 has. */
    private static Grid<Character> emptyRoom() {
        return Grid.of(Rules.MAP_WIDTH, Rules.MAP_HEIGHT, p ->
                p.x() == 0 || p.y() == 0 || p.x() == Rules.MAP_WIDTH - 1 || p.y() == Rules.MAP_HEIGHT - 1
                        ? TileFactory.WALL : TileFactory.FLOOR);
    }
}
