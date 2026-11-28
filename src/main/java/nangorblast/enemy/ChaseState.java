package nangorblast.enemy;

/** The two conditions of a chase enemy (F05.2 #2). */
public enum ChaseState {
    /** The player is out of range; the enemy walks its patrol path. */
    PATROL,
    /** The player is within range; the enemy walks toward the player. */
    CHASE
}
