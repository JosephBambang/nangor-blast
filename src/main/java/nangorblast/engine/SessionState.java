package nangorblast.engine;

import java.util.List;

import nangorblast.core.GameSnapshot;
import nangorblast.core.GameState;
import nangorblast.core.InputEvent;

/**
 * One screen of the program (State pattern). Each state decides what a key does and which
 * state comes next; {@link GameSession} only forwards to the current state.
 */
interface SessionState {

    GameState gameState();

    GameSnapshot.Screen screen();

    void handle(GameSession session, InputEvent event);

    default void tick(GameSession session, double dt) {
        // Most screens do not advance game time.
    }

    default String menuTitle() {
        return "";
    }

    default List<String> menuOptions() {
        return List.of();
    }

    default int selectedOption() {
        return 0;
    }

    default List<String> lines(GameSession session) {
        return List.of();
    }

    /** The map part of the snapshot; most screens have none. */
    default SnapshotBuilder.MapView mapView(GameSession session) {
        return SnapshotBuilder.MapView.EMPTY;
    }
}
