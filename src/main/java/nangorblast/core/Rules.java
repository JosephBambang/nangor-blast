package nangorblast.core;

/**
 * Spec constants shared by more than one stream. Constants used by one stream only (bomb
 * fuses, boss timings) live in that stream.
 */
public final class Rules {

    private Rules() {
    }

    /** F00.3 #1, F07.1 #1. */
    public static final int MAP_WIDTH = 14;
    public static final int MAP_HEIGHT = 10;
    /** F00.3 #2, F05.2. */
    public static final int NORMAL_ENEMY_COUNT = 5;

    /** F00.2 #6. */
    public static final int START_TIMER_SECONDS = 300;

    /** F01.1. */
    public static final int START_LIVES = 3;
    public static final int MAX_LIVES = 5;
    public static final int START_BOMB_CAPACITY = 1;
    public static final int MAX_BOMB_CAPACITY = 3;
    public static final int START_BLAST_RANGE = 1;
    public static final int MAX_BLAST_RANGE = 5;

    /** F01.2.2 #4, F01.2.4 #2. */
    public static final double RESPAWN_INVULNERABILITY_SECONDS = 1.5;

    /** F08.1 score table. */
    public static final int SCORE_NORMAL_ENEMY = 100;
    public static final int SCORE_BOSS = 500;
    public static final int SCORE_PER_LIFE = 100;
    public static final int SCORE_PER_SECOND = 10;
}
