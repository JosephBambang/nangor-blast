package nangorblast.engine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.GameSnapshot.Screen;
import nangorblast.core.GameState;
import nangorblast.core.InputEvent;
import nangorblast.core.InvalidMapException;
import nangorblast.core.MapDesigner;
import nangorblast.core.MapDesigner.Brush;
import nangorblast.core.MapLoadException;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;

/**
 * The Map Maker screen (B03): a cursor on the draft, a brush, and three save slots. A map is
 * saved or played only when it passes F00.3. The draft lives in the {@link MapDesigner}, so it
 * is still there after a visit to the main menu.
 */
final class MapMaker implements SessionState {

    private static final Logger LOG = LoggerFactory.getLogger(MapMaker.class);
    static final int SLOTS = 3;

    private final MapDesigner designer;
    private final Path folder;
    private Position cursor = new Position(1, 1);
    private int brush;
    private int slot = 1;

    MapMaker(MapDesigner designer, Path folder) {
        this.designer = designer;
        this.folder = folder;
    }

    @Override
    public GameState gameState() {
        return GameState.MENU;
    }

    @Override
    public Screen screen() {
        return Screen.MAP_EDITOR;
    }

    @Override
    public String menuTitle() {
        return "MAP MAKER";
    }

    /** The highlighted cell, counted row by row. */
    @Override
    public int selectedOption() {
        return cursor.y() * designer.width() + cursor.x();
    }

    @Override
    public List<String> lines(GameSession session) {
        Brush b = currentBrush();
        return List.of(
                "BRUSH " + b.symbol() + "  " + b.label(),
                "SLOT " + slot + "   " + file().getFileName() + (Files.exists(file()) ? "" : "  (empty)"),
                "Arrows move   Space/Enter paint   Q/E brush",
                "1-3 slot S save L load V check N new P play");
    }

    @Override
    public SnapshotBuilder.MapView mapView(GameSession session) {
        List<SpriteId> cells = new ArrayList<>(designer.width() * designer.height());
        for (int y = 0; y < designer.height(); y++) {
            for (int x = 0; x < designer.width(); x++) {
                cells.add(designer.spriteAt(new Position(x, y)));
            }
        }
        return new SnapshotBuilder.MapView(designer.width(), designer.height(), cells, List.of(), Optional.empty(),
                0, 0);
    }

    @Override
    public void handle(GameSession session, InputEvent event) {
        session.clearMessage();
        switch (event.key()) {
            case UP -> moveCursor(0, -1);
            case DOWN -> moveCursor(0, 1);
            case LEFT -> moveCursor(-1, 0);
            case RIGHT -> moveCursor(1, 0);
            case ENTER -> paint();
            case ESCAPE -> session.toMainMenu();
            case CHARACTER -> handleCharacter(session, event);
            default -> reject(session, event);
        }
    }

    private void handleCharacter(GameSession session, InputEvent event) {
        switch (Character.toLowerCase(event.character())) {
            case ' ' -> paint();
            case 'q' -> brush = Math.floorMod(brush - 1, designer.brushes().size());
            case 'e' -> brush = Math.floorMod(brush + 1, designer.brushes().size());
            case '1', '2', '3' -> slot = event.character() - '0';
            case 's' -> save(session);
            case 'l' -> load(session);
            case 'v' -> check(session);
            case 'n' -> designer.clear();
            case 'p' -> play(session);
            default -> reject(session, event);
        }
    }

    private void moveCursor(int dx, int dy) {
        cursor = new Position(Math.floorMod(cursor.x() + dx, designer.width()),
                Math.floorMod(cursor.y() + dy, designer.height()));
    }

    private void paint() {
        designer.place(cursor, currentBrush().symbol());
    }

    private void check(GameSession session) {
        List<String> problems = designer.validate();
        if (problems.isEmpty()) {
            session.showInfo("The map is valid.");
        } else {
            String more = problems.size() > 1 ? " (+" + (problems.size() - 1) + " more)" : "";
            session.showError(problems.get(0) + more);
        }
    }

    private boolean save(GameSession session) {
        try {
            designer.save(file());
            LOG.info("Saved map to {}", file());
            session.showInfo("Saved to " + file().getFileName());
            return true;
        } catch (InvalidMapException e) {
            session.showError("Not saved: " + e.getMessage());
        } catch (IOException e) {
            LOG.error("Cannot save the map", e);
            session.showError("Cannot write " + file().getFileName());
        }
        return false;
    }

    private void load(GameSession session) {
        try {
            designer.load(file());
            session.showInfo("Loaded " + file().getFileName());
        } catch (MapLoadException e) {
            LOG.warn("Cannot load a map into the Map Maker", e);
            session.showError(Files.exists(file()) ? "Not loaded: " + e.getMessage() : "Slot " + slot + " is empty");
        }
    }

    /** Saves first, so the game always loads, validates, and restarts from a file. */
    private void play(GameSession session) {
        if (save(session)) {
            session.startNewGame(file());
        }
    }

    private void reject(GameSession session, InputEvent event) {
        session.showError("Invalid input " + event.describe() + ".");
    }

    private Brush currentBrush() {
        return designer.brushes().get(brush);
    }

    private Path file() {
        return folder.resolve("custom-" + slot + ".map");
    }
}
