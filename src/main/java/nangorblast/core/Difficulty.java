package nangorblast.core;

/**
 * The mode chosen before a game (BXX creativity bonus). Hard is the game of the spec; Easy and
 * Medium slow the enemies down and weaken Mantis; Creative keeps the enemies but the player takes
 * no damage and has no time limit, which lets anyone reach the win screen.
 */
public enum Difficulty {
    CREATIVE("CREATIVE", 1.0, 1.0, true, false),
    EASY("EASY", 0.5, 0.5, false, true),
    MEDIUM("MEDIUM", 0.75, 0.75, false, true),
    HARD("HARD", 1.0, 1.0, false, true);

    /** The mode of the spec, chosen when nobody picks another. */
    public static final Difficulty DEFAULT = HARD;

    private final String label;
    private final double enemySpeedShare;
    private final double bossHealthShare;
    private final boolean invulnerable;
    private final boolean timed;

    Difficulty(String label, double enemySpeedShare, double bossHealthShare, boolean invulnerable, boolean timed) {
        this.label = label;
        this.enemySpeedShare = enemySpeedShare;
        this.bossHealthShare = bossHealthShare;
        this.invulnerable = invulnerable;
        this.timed = timed;
    }

    /** Name for the HUD and the menus. */
    public String label() {
        return label;
    }

    /** Share of the normal speed of Normal Enemies and Hatchlings. */
    public double enemySpeedShare() {
        return enemySpeedShare;
    }

    /** {@code full} health in this mode, rounded and at least 1. */
    public int scaledHealth(int full) {
        return Math.max(1, (int) Math.round(full * bossHealthShare));
    }

    /** Whether the player takes no damage at all. */
    public boolean invulnerable() {
        return invulnerable;
    }

    /** Whether the 300 s timer runs and the win bonus of F08.1 applies. */
    public boolean timed() {
        return timed;
    }
}
