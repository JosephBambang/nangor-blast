package nangorblast.core;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** The map being drawn in the Map Maker (B03). Implemented by the editor stream. */
public interface MapDesigner {

    /** Something that can be painted: its map symbol (F07.2) and a name for the screen. */
    record Brush(char symbol, String label) {
    }

    List<Brush> brushes();

    int width();

    int height();

    /** What the tile at {@code p} looks like. */
    SpriteId spriteAt(Position p);

    /**
     * Paints one tile. A symbol that a map has exactly once (player, boss, exit) moves there.
     *
     * @throws IllegalArgumentException if no brush has this symbol or {@code p} is outside the map
     */
    void place(Position p, char symbol);

    /** Starts over with an empty room. */
    void clear();

    /** Every reason the map cannot be played (F00.3); empty for a valid map. */
    List<String> validate();

    /**
     * Replaces the draft with a saved map; the draft is unchanged if this fails.
     *
     * @throws MapLoadException if the file cannot be read or is not a map of the right size
     */
    void load(Path file) throws MapLoadException;

    /**
     * Writes the draft, only if it can be played.
     *
     * @throws InvalidMapException naming the first problem of {@link #validate}
     * @throws IOException         if the file cannot be written
     */
    void save(Path file) throws InvalidMapException, IOException;
}
