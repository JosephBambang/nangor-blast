package nangorblast.enemy;

import java.util.List;

import nangorblast.core.Position;

/**
 * The White Glacier boss (F05.3.5): 8 health, phase 2 at 4. Attacks: Scythe Swipe and Jump
 * Slam (both leave it vulnerable). Spiderling and Wall Crawl arrive with E-05.
 */
public class Mantis extends BossEnemy {

    public static final int MAX_HEALTH = 8;

    public Mantis(Position position, Arena arena) {
        this(position, arena, defaultAttacks());
    }

    /** For tests: a Mantis with the given attacks. */
    public Mantis(Position position, Arena arena, List<AttackPattern> attacks) {
        super(position, MAX_HEALTH, arena, attacks);
    }

    private static List<AttackPattern> defaultAttacks() {
        return List.of(new ScytheSwipe(), new JumpSlam());
    }
}
