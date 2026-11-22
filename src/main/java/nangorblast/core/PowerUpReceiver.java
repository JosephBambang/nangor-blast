package nangorblast.core;

/** The effects a power-up can apply to a player (F06.2). Each method enforces its own cap. */
public interface PowerUpReceiver {

    /** Bomb Up: bomb capacity +1, max 3. */
    void increaseBombCapacity();

    /** Fire Up: blast range +1, max 5. */
    void increaseBlastRange();

    /** Speed Up: speed +50% of the base speed, max +100%. */
    void increaseSpeed();

    /** Remote Detonator: unlocks the Remote Bomb. */
    void unlockRemote();

    /** Heart: one more life, max 5. */
    void addLife();
}
