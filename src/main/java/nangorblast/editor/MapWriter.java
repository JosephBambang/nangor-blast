package nangorblast.editor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Grid;
import nangorblast.core.Position;

/** Writes a map as text, one line per row, in the format {@code TextMapLoader} reads (B03). */
public final class MapWriter {

    public void save(Grid<Character> map, Path file) throws IOException {
        Files.write(file, rows(map), StandardCharsets.UTF_8);
    }

    /** The map as rows of symbols. */
    static List<String> rows(Grid<Character> map) {
        List<String> rows = new ArrayList<>(map.height());
        for (int y = 0; y < map.height(); y++) {
            StringBuilder row = new StringBuilder(map.width());
            for (int x = 0; x < map.width(); x++) {
                row.append(map.get(new Position(x, y)).charValue());
            }
            rows.add(row.toString());
        }
        return rows;
    }
}
