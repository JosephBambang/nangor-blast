package nangorblast.core;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * An immutable picture of the game for one frame. The {@code game-loop} thread builds it at
 * the end of each tick; views read it on their own thread, so it must never share mutable
 * state with the model.
 *
 * @param sequence     increases with every published snapshot; lets a view skip redraws
 * @param state        the game state (F09.2)
 * @param screen       which screen to draw
 * @param width        map width in tiles, 0 when no game is loaded
 * @param height       map height in tiles, 0 when no game is loaded
 * @param cells        top sprite per cell, row by row; empty when no game is loaded
 * @param players      HUD data per player
 * @param boss         HUD data for the boss, if one is alive
 * @param score        current score (F08.1)
 * @param timeLeft     whole seconds left on the timer, rounded up
 * @param menuTitle    title of the current menu, or empty
 * @param menuOptions  options of the current menu, or empty
 * @param selectedOption index of the highlighted option, or of the highlighted cell in the Map Maker
 * @param lines        body text, for example the How to Play page
 * @param message      status or error line, or empty
 * @param messageIsError whether {@code message} is an error
 */
public record GameSnapshot(
        long sequence,
        GameState state,
        Screen screen,
        int width,
        int height,
        List<SpriteId> cells,
        List<PlayerHud> players,
        Optional<BossHud> boss,
        int score,
        int timeLeft,
        String menuTitle,
        List<String> menuOptions,
        int selectedOption,
        List<String> lines,
        String message,
        boolean messageIsError) {

    /** Which screen a view draws. */
    public enum Screen {
        MAIN_MENU,
        HOW_TO_PLAY,
        GAME,
        PAUSE,
        GAME_OVER,
        /** The Map Maker (B03): {@code cells} is the draft and {@code selectedOption} the highlighted cell. */
        MAP_EDITOR
    }

    /** HUD data for one player. */
    public record PlayerHud(int playerId, int lives, BombType selectedBomb, boolean remoteUnlocked,
                            int bombCapacity, int blastRange, boolean invulnerable) {
    }

    /** HUD data for the boss. */
    public record BossHud(int health, int maxHealth, int phase, boolean vulnerable) {
    }

    public GameSnapshot {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(screen, "screen");
        cells = List.copyOf(cells);
        players = List.copyOf(players);
        Objects.requireNonNull(boss, "boss");
        menuTitle = Objects.requireNonNullElse(menuTitle, "");
        menuOptions = List.copyOf(menuOptions);
        lines = List.copyOf(lines);
        message = Objects.requireNonNullElse(message, "");
        if (cells.size() != width * height) {
            throw new IllegalArgumentException("cells has " + cells.size() + " entries for " + width + "x" + height);
        }
    }

    /** The top sprite at column {@code x}, row {@code y}. */
    public SpriteId cell(int x, int y) {
        return cells.get(y * width + x);
    }

    public boolean hasMap() {
        return width > 0 && height > 0;
    }
}
