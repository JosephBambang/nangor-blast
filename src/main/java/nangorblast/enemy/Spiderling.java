package nangorblast.enemy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import nangorblast.core.GameWorld;
import nangorblast.core.Position;

/**
 * Spiderling (F05.3.5): Mantis summons 3 {@link Hatchling}s on free tiles near itself; 4 in
 * phase 2. It hits no tiles and does not leave the boss vulnerable.
 */
public class Spiderling implements AttackPattern {

    public static final int SUMMONS = 3;
    public static final int SUMMONS_PHASE_TWO = 4;
    /** Spiderling is not picked while this many Hatchlings are alive, so they cannot pile up. */
    public static final int MAX_ALIVE = 4;
    /** Active time (F05.3.5). */
    public static final double DURATION_SECONDS = 1.0;

    private final List<Hatchling> summoned = new ArrayList<>();
    private final double hatchlingSpeed;

    public Spiderling() {
        this(NormalEnemy.BASE_SPEED);
    }

    /** Summons Hatchlings that walk at {@code hatchlingSpeed} tiles per second (BXX modes). */
    public Spiderling(double hatchlingSpeed) {
        this.hatchlingSpeed = hatchlingSpeed;
    }

    @Override
    public boolean canUse(BossEnemy boss, GameWorld world) {
        summoned.removeIf(h -> !h.isActive());
        return summoned.size() < MAX_ALIVE;
    }

    @Override
    public List<Position> targetTiles(BossEnemy boss, GameWorld world) {
        return List.of();
    }

    @Override
    public void execute(BossEnemy boss, GameWorld world) {
        int count = boss.phase() >= 2 ? SUMMONS_PHASE_TWO : SUMMONS;
        for (int i = 0; i < count; i++) {
            Hatchling probe = new Hatchling(boss.position(), hatchlingSpeed);
            Optional<Position> free = world.nearestFreeTile(boss.position(), probe);
            if (free.isEmpty()) {
                return; // no room left near the boss
            }
            Hatchling hatchling = new Hatchling(free.get(), hatchlingSpeed);
            summoned.add(hatchling);
            world.spawn(hatchling);
        }
    }

    @Override
    public double duration(int phase) {
        return DURATION_SECONDS;
    }

    @Override
    public boolean makesVulnerable() {
        return false;
    }
}
