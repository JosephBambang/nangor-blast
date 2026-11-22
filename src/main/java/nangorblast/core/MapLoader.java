package nangorblast.core;

import java.nio.file.Path;

/** Reads a map file into {@link MapData} (W-01). Implemented by the world stream. */
public interface MapLoader {

    /**
     * @throws MapLoadException if the file cannot be read or contains an unknown symbol
     */
    MapData load(Path file) throws MapLoadException;
}
