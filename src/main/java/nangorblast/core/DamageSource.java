package nangorblast.core;

/**
 * Something that deals damage: an explosion, a boss attack, enemy contact, or a hazard.
 * An explosion usually implements this itself, so that type-specific rules (a Pumped Bomb
 * breaks Reinforced Blocks and deals 2 to a boss) stay in the bomb classes.
 */
public interface DamageSource {

    /** Owner value for damage that no player caused. */
    int NO_OWNER = -1;

    DamageKind kind();

    /**
     * Identifies one activation, for example one explosion or one boss attack. A target hit
     * more than once by the same activation takes damage only once (F01.2.2 #2). Get a fresh
     * value from {@link GameWorld#nextActivationId()}.
     */
    long activationId();

    /** Damage dealt to a vulnerable boss (F05.3.1 rule 5). */
    default int bossDamage() {
        return 1;
    }

    /** Whether this source destroys a Reinforced Block (F04.2.3). */
    default boolean breaksReinforced() {
        return false;
    }

    /** The player who caused the damage, or {@link #NO_OWNER}. */
    default int ownerId() {
        return NO_OWNER;
    }

    /** A plain damage source with default rules. */
    static DamageSource of(DamageKind kind, long activationId) {
        return new Damage(kind, activationId, 1, false, NO_OWNER);
    }

    /** Immutable {@link DamageSource} value. */
    record Damage(DamageKind kind, long activationId, int bossDamage, boolean breaksReinforced, int ownerId)
            implements DamageSource {
    }
}
