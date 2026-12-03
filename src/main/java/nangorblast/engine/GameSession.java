package nangorblast.engine;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.Difficulty;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameState;
import nangorblast.core.InputEvent;
import nangorblast.core.InvalidMapException;
import nangorblast.core.MapDesigner;
import nangorblast.core.MapLoadException;
import nangorblast.input.Action;
import nangorblast.input.KeyBindings;

/**
 * The program's state machine (controller in MVC): holds the current screen and the current
 * game, routes input to the screen, and builds snapshots. Called only from the
 * {@code game-loop} thread.
 */
public final class GameSession {

    private static final Logger LOG = LoggerFactory.getLogger(GameSession.class);

    private static final String CONTROLS_FORMAT = "%-24s %-16s %s";

    private final GameInitializer initializer;
    private final KeyBindings bindings;
    private final Path mapFile;
    /** The map of the current game, which restart plays again: the configured one or a Map Maker one. */
    private Path currentMapFile;
    /** The mode of the current game, which restart plays again (BXX). */
    private Difficulty difficulty = Difficulty.DEFAULT;
    private MapMaker mapMaker;
    private SessionState state = new States.MainMenu(); // F09.1.2 #1
    private Game game;
    private String message = "";
    private boolean messageIsError;
    private boolean running = true;
    private long sequence;

    public GameSession(GameInitializer initializer, KeyBindings bindings, Path mapFile) {
        this.initializer = Objects.requireNonNull(initializer, "initializer");
        this.bindings = Objects.requireNonNull(bindings, "bindings");
        this.mapFile = Objects.requireNonNull(mapFile, "mapFile");
        this.currentMapFile = mapFile;
    }

    public static GameSession fromConfig(GameModules modules, GameConfig config) {
        return new GameSession(new GameInitializer(modules, config.randomSeed(), config.playerCount()),
                config.keyBindings(), config.mapFile());
    }

    // ---- driven by the game loop ----------------------------------------------------------

    public void handle(InputEvent event) {
        if (event.key() == InputEvent.Key.CLOSE) {
            exit();
            return;
        }
        state.handle(this, event);
    }

    public void tick(double dt) {
        state.tick(this, dt);
    }

    public boolean isRunning() {
        return running;
    }

    public GameState gameState() {
        return state.gameState();
    }

    public GameSnapshot snapshot() {
        SnapshotBuilder.MapView map = state.mapView(this);
        return new GameSnapshot(++sequence, state.gameState(), state.screen(), map.width(), map.height(),
                map.cells(), map.tiles(), map.entities(), map.players(), map.boss(), map.score(), map.timeLeft(),
                state.menuTitle(), state.menuOptions(), state.selectedOption(), state.lines(this),
                message, messageIsError, game == null ? Difficulty.DEFAULT : game.difficulty());
    }

    // ---- transitions used by the states --------------------------------------------------

    void change(SessionState next) {
        LOG.info("Screen {} -> {}", state.screen(), next.screen());
        state = next;
    }

    /** BXX: asks for the mode of a game on {@code map}; Esc returns to {@code back}. */
    void chooseMode(Path map, SessionState back) {
        clearMessage();
        change(new States.ModeMenu(map, back));
    }

    /** F00.2; an invalid map shows an error and stays in the menu (F00.3 #7). */
    void startNewGame(Path map, Difficulty mode) {
        currentMapFile = map;
        difficulty = mode;
        try {
            game = initializer.newGame(map, mode);
            clearMessage();
            change(new States.Playing());
        } catch (MapLoadException | InvalidMapException e) {
            LOG.error("Cannot start the game", e);
            game = null;
            showError("Cannot start: " + e.getMessage());
            change(new States.MainMenu());
        }
    }

    /** F00.4: a new game from the same map file. */
    void restart() {
        LOG.info("Restart");
        startNewGame(currentMapFile, difficulty);
    }

    void resume() {
        clearMessage();
        game.setGameState(GameState.PLAYING);
        change(new States.Playing());
    }

    void pause() {
        game.setGameState(GameState.PAUSED);
        change(new States.Paused());
    }

    void toMainMenu() {
        game = null;
        clearMessage();
        change(new States.MainMenu());
    }

    /** B03. The first visit starts from the configured map, later visits from the last draft. */
    void openMapMaker() {
        if (mapMaker == null) {
            MapDesigner designer = initializer.mapDesigner();
            try {
                designer.load(mapFile);
            } catch (MapLoadException e) {
                LOG.warn("The Map Maker starts empty", e);
            }
            mapMaker = new MapMaker(designer, mapFile.toAbsolutePath().getParent());
        }
        clearMessage();
        change(mapMaker);
    }

    void exit() {
        LOG.info("Exit requested");
        running = false;
    }

    /** Turns a key into a player command and runs it (F09.3 user input, player action). */
    void dispatch(InputEvent event) {
        bindings.lookup(event).ifPresentOrElse(binding -> {
            // Single player: player 2's keys also drive player 1, so arrows work too.
            int target = initializer.playerCount() == 1 ? 1 : binding.playerId();
            bindings.toCommand(event, target).ifPresent(game::execute);
        }, () -> LOG.debug("Unbound key {}", event.describe()));
    }

    /** The map that Start Game plays. */
    Path mapFile() {
        return mapFile;
    }

    Game game() {
        return game;
    }

    KeyBindings bindings() {
        return bindings;
    }

    void showError(String text) {
        message = text;
        messageIsError = true;
    }

    void showInfo(String text) {
        message = text;
        messageIsError = false;
    }

    void clearMessage() {
        message = "";
        messageIsError = false;
    }

    /** F09.1.1 How to Play: goal, rules, and the configured controls. */
    List<String> howToPlayLines() {
        List<String> lines = new ArrayList<>();
        lines.add("Goal: defeat the 5 enemies and the boss Mantis, then reach the exit");
        lines.add("before the 300-second timer runs out. You have 3 lives.");
        lines.add("Modes: Creative (no damage, no timer), Easy, Medium, Hard.");
        lines.add("Bombs: Normal explodes after 3 s. Pumped explodes after 4.5 s with");
        lines.add("+2 range and breaks Reinforced Blocks. Remote explodes only when you");
        lines.add("detonate it, after you pick up the Remote Detonator (r).");
        lines.add("Ice Tiles (I) make you slide. Walk into a bomb to kick it.");
        lines.add("Mantis takes damage only while it is highlighted, after an attack.");
        lines.add("");
        boolean coop = initializer.playerCount() == 2;
        lines.add(coop ? String.format(CONTROLS_FORMAT, "Controls:", "Player 1", "Player 2") : "Controls:");
        for (Action action : Action.values()) {
            // One line per action, so the page also fits the terminal in co-op.
            String one = keyNames(1, action);
            String two = keyNames(2, action);
            String both = two.isEmpty() ? one : one + " / " + two; // single player: both keymaps work
            lines.add(String.format(CONTROLS_FORMAT, "  " + action.label(), coop ? one : both, coop ? two : "")
                    .stripTrailing());
        }
        return lines;
    }

    private String keyNames(int playerId, Action action) {
        return bindings.keysFor(playerId, action).stream().map(KeyBindings::displayName)
                .collect(Collectors.joining(" / "));
    }
}
