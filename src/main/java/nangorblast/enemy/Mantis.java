package nangorblast.enemy;

import java.util.List;

import nangorblast.core.Position;

/**
 * The White Glacier boss (F05.3.5): 8 health, phase 2 at 4; Easy and Medium give it less (BXX). Attacks: Scythe Swipe and Jump
 * Slam (both leave it vulnerable), Spiderling, and Wall Crawl (followed by a Scythe Swipe in
 * phase 2).
 */
public class Mantis extends BossEnemy {

    public static final int MAX_HEALTH = 8;

    public Mantis(Position position, Arena arena) {
        this(position, arena, MAX_HEALTH, NormalEnemy.BASE_SPEED);
    }

    /** A Mantis for a mode of the BXX bonus: its health and the speed of its Hatchlings. */
    public Mantis(Position position, Arena arena, int maxHealth, double hatchlingSpeed) {
        super(position, maxHealth, arena, defaultAttacks(hatchlingSpeed));
    }

    /** For tests: a Mantis with the given attacks. */
    public Mantis(Position position, Arena arena, List<AttackPattern> attacks) {
        super(position, MAX_HEALTH, arena, attacks);
    }

    private static List<AttackPattern> defaultAttacks(double hatchlingSpeed) {
        ScytheSwipe scythe = new ScytheSwipe();
        return List.of(scythe, new JumpSlam(), new Spiderling(hatchlingSpeed), new WallCrawl(scythe));
    }
}
