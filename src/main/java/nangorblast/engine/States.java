package nangorblast.engine;

import java.util.List;

import nangorblast.core.GameSnapshot.Screen;
import nangorblast.core.GameState;
import nangorblast.core.InputEvent;

/** The concrete screens of the program and their transitions (F09.1, F09.2, F09.5). */
final class States {

    private States() {
    }

    /** F09.1.1: Start Game, How to Play, Exit, and the Map Maker of B03. */
    static final class MainMenu extends MenuState {

        MainMenu() {
            super(List.of("Start Game", "How to Play", "Map Maker", "Exit"));
        }

        @Override
        public GameState gameState() {
            return GameState.MENU;
        }

        @Override
        public Screen screen() {
            return Screen.MAIN_MENU;
        }

        @Override
        public String menuTitle() {
            return "NANGOR BLAST";
        }

        @Override
        void choose(GameSession session, int index) {
            switch (index) {
                case 0 -> session.startNewGame();      // F09.1.2 #3
                case 1 -> session.change(new HowToPlay()); // F09.1.2 #4
                case 2 -> session.openMapMaker();      // B03
                default -> session.exit();             // F09.1.2 #5
            }
        }
    }

    /** F09.1.2 #4: instructions, goal, and controls; Enter or Esc returns to the menu. */
    static final class HowToPlay implements SessionState {

        @Override
        public GameState gameState() {
            return GameState.MENU;
        }

        @Override
        public Screen screen() {
            return Screen.HOW_TO_PLAY;
        }

        @Override
        public String menuTitle() {
            return "HOW TO PLAY";
        }

        @Override
        public List<String> lines(GameSession session) {
            return session.howToPlayLines();
        }

        @Override
        public void handle(GameSession session, InputEvent event) {
            if (event.key() == InputEvent.Key.ENTER || event.key() == InputEvent.Key.ESCAPE) {
                session.clearMessage();
                session.change(new MainMenu());
            } else {
                session.showError("Invalid input " + event.describe() + ". Press Enter or Esc to go back.");
            }
        }
    }

    /** F09.3: the game runs; keys become player commands. */
    static final class Playing implements SessionState {

        @Override
        public GameState gameState() {
            return GameState.PLAYING;
        }

        @Override
        public Screen screen() {
            return Screen.GAME;
        }

        @Override
        public SnapshotBuilder.MapView mapView(GameSession session) {
            return SnapshotBuilder.mapView(session.game());
        }

        @Override
        public void handle(GameSession session, InputEvent event) {
            if (session.bindings().isPause(event)) {
                session.pause(); // F09.5
                return;
            }
            session.dispatch(event);
        }

        @Override
        public void tick(GameSession session, double dt) {
            Game game = session.game();
            game.tick(dt);
            if (game.gameState().isOver()) {
                session.change(new GameOver(game.gameState())); // F09.4
            }
        }
    }

    /** F09.5: everything is frozen; resume, restart, or return to the menu. */
    static final class Paused extends MenuState {

        Paused() {
            super(List.of("Resume", "Restart", "Main Menu"));
        }

        @Override
        public GameState gameState() {
            return GameState.PAUSED;
        }

        @Override
        public Screen screen() {
            return Screen.PAUSE;
        }

        @Override
        public SnapshotBuilder.MapView mapView(GameSession session) {
            return SnapshotBuilder.mapView(session.game());
        }

        @Override
        public String menuTitle() {
            return "PAUSED";
        }

        @Override
        boolean handleExtra(GameSession session, InputEvent event) {
            if (session.bindings().isPause(event)) {
                session.resume();
                return true;
            }
            return false;
        }

        @Override
        void choose(GameSession session, int index) {
            switch (index) {
                case 0 -> session.resume();
                case 1 -> session.restart();
                default -> session.toMainMenu();
            }
        }
    }

    /** F09.4: WIN or LOSE with the final score (F08.1 #6). */
    static final class GameOver extends MenuState {

        private final GameState result;

        GameOver(GameState result) {
            super(List.of("Play Again", "Main Menu", "Exit"));
            this.result = result;
        }

        @Override
        public GameState gameState() {
            return result;
        }

        @Override
        public Screen screen() {
            return Screen.GAME_OVER;
        }

        @Override
        public SnapshotBuilder.MapView mapView(GameSession session) {
            return SnapshotBuilder.mapView(session.game());
        }

        @Override
        public String menuTitle() {
            return result == GameState.WIN ? "YOU WIN" : "GAME OVER";
        }

        @Override
        public List<String> lines(GameSession session) {
            Game game = session.game();
            String reason;
            if (result == GameState.WIN) {
                reason = game.currentMap().name() + " cleared!";
            } else if (game.timer() <= 0) {
                reason = "Time ran out.";
            } else {
                reason = "No lives left.";
            }
            return List.of(reason, "Final score: " + game.score());
        }

        @Override
        void choose(GameSession session, int index) {
            switch (index) {
                case 0 -> session.restart();
                case 1 -> session.toMainMenu();
                default -> session.exit();
            }
        }
    }
}
