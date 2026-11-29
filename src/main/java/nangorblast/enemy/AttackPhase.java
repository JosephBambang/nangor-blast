package nangorblast.enemy;

/** The steps of the boss attack cycle (F05.3.1, Mekanisme Serangan Boss). State pattern. */
public enum AttackPhase {
    /** Waiting to pick the next attack. */
    IDLE,
    /** The target tiles show a warning for 1 second (rule 4). */
    WARNING,
    /** The attack is active for its duration (rule 6). */
    ATTACKING,
    /** 5 seconds of rest; vulnerable for the first 4 after some attacks (rule 7, Aturan Umum Boss 4). */
    COOLDOWN
}
