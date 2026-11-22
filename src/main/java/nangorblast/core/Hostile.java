package nangorblast.core;

/**
 * The enemy role: Normal Enemies, Hatchlings, and bosses. The engine uses it for contact
 * damage, the win check, and the boss HUD. Attribute names follow spec tables F05.1 and F05.3.1.
 */
public interface Hostile {

    boolean isBoss();

    int health();

    int maxHealth();

    /** Score awarded when defeated (F08.1). */
    int scoreValue();

    /** Current boss phase, 1 or 2; always 1 for a normal enemy. */
    default int phase() {
        return 1;
    }

    /** Whether the boss currently takes damage; a normal enemy always does (F03.2 #5). */
    default boolean isVulnerable() {
        return true;
    }

    /** Whether this enemy must be defeated before the exit wins the game (F09.4). */
    default boolean requiredForWin() {
        return true;
    }

    /** Whether touching this enemy costs the player a life (F01.2.2 #1). */
    default boolean dealsContactDamage() {
        return true;
    }
}
