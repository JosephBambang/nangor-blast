package nangorblast.view;

import nangorblast.core.SpriteId;

/**
 * Glyphs and colors from {@code doc/DESIGN.md}, shared by the CLI and GUI views.
 * When a token changes, change it in DESIGN.md and here together.
 */
public final class Palette {

    private Palette() {
    }

    /** DESIGN.md color tokens. */
    public static final String BACKGROUND = "#0B1220";
    public static final String FLOOR = "#1C2A3F";
    public static final String WALL = "#5B6B82";
    public static final String DESTRUCTIBLE = "#A8743A";
    public static final String REINFORCED = "#8C8FA3";
    public static final String ICE = "#7FD4F5";
    public static final String EXIT = "#3DDC84";
    public static final String PLAYER = "#FFFFFF";
    public static final String PLAYER_TWO = "#FFD34D";
    public static final String ENEMY = "#F2545B";
    public static final String BOSS = "#C77DFF";
    public static final String BOMB = "#F5F5F5";
    public static final String BOMB_PUMPED = "#FF7AB6";
    public static final String BOMB_REMOTE = "#B8C0FF";
    public static final String EXPLOSION = "#FF9F1C";
    public static final String WARNING = "#FFE600";
    public static final String POWERUP = "#4ADE80";
    /** GUI only: Deeper's face. */
    public static final String SKIN = "#F2C9A0";
    public static final String HUD_TEXT = "#E6EDF3";
    public static final String HUD_MUTED = "#8B98A9";
    public static final String DANGER = "#FF4D4D";

    /** Timer turns {@link #DANGER} below this many seconds (DESIGN.md hud-timer-low). */
    public static final int LOW_TIME_SECONDS = 30;

    /**
     * How one sprite is drawn.
     *
     * @param glyph      the character (F07.2 legend)
     * @param foreground hex color of the glyph
     * @param background hex color behind it
     */
    public record Style(char glyph, String foreground, String background) {
    }

    /** DESIGN.md components; exhaustive so a new {@link SpriteId} fails to compile until styled. */
    public static Style style(SpriteId sprite) {
        return switch (sprite) {
            case FLOOR -> new Style('.', FLOOR, BACKGROUND);
            case WALL -> new Style('#', WALL, BACKGROUND);
            case DESTRUCTIBLE -> new Style('D', DESTRUCTIBLE, BACKGROUND);
            case REINFORCED -> new Style('R', REINFORCED, BACKGROUND);
            case ICE -> new Style('I', ICE, BACKGROUND);
            case EXIT -> new Style('X', EXIT, BACKGROUND);
            case POWERUP_BOMB -> new Style('+', POWERUP, BACKGROUND);
            case POWERUP_FIRE -> new Style('f', POWERUP, BACKGROUND);
            case POWERUP_SPEED -> new Style('s', POWERUP, BACKGROUND);
            case POWERUP_REMOTE -> new Style('r', POWERUP, BACKGROUND);
            case POWERUP_HEART -> new Style('h', POWERUP, BACKGROUND);
            case BOMB_NORMAL -> new Style('o', BOMB, BACKGROUND);
            case BOMB_PUMPED -> new Style('O', BOMB_PUMPED, BACKGROUND);
            case BOMB_REMOTE -> new Style('@', BOMB_REMOTE, BACKGROUND);
            case ENEMY -> new Style('E', ENEMY, BACKGROUND);
            case BOSS -> new Style('B', BOSS, BACKGROUND);
            case BOSS_VULNERABLE -> new Style('B', BACKGROUND, BOSS);
            case PLAYER -> new Style('P', PLAYER, BACKGROUND);
            case PLAYER_INVULNERABLE -> new Style('P', HUD_MUTED, BACKGROUND);
            case PLAYER_TWO -> new Style('Q', PLAYER_TWO, BACKGROUND);
            case PLAYER_TWO_INVULNERABLE -> new Style('Q', HUD_MUTED, BACKGROUND);
            case WARNING -> new Style('!', WARNING, BACKGROUND);
            case EXPLOSION -> new Style('*', EXPLOSION, BACKGROUND);
        };
    }

    /** Parses {@code #RRGGBB} into {@code {r, g, b}}. */
    public static int[] rgb(String hex) {
        int value = Integer.parseInt(hex.substring(1), 16);
        return new int[] {(value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF};
    }
}
