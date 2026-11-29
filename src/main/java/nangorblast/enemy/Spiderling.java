package nangorblast.enemy;

import java.util.List;
import java.util.Optional;

import nangorblast.core.EntityKind;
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

    @Override
    public boolean canUse(BossEnemy boss, GameWorld world) {
        return aliveHatchlings(world) < MAX_ALIVE;
    }

    @Override
    public List<Position> targetTiles(BossEnemy boss, GameWorld world) {
        return List.of();
    }

    @Override
    public void execute(BossEnemy boss, GameWorld world) {
        int count = boss.phase() >= 2 ? SUMMONS_PHASE_TWO : SUMMONS;
        for (int i = 0; i < count; i++) {
            Hatchling probe = new Hatchling(boss.position());
            Optional<Position> free = world.nearestFreeTile(boss.position(), probe);
            if (free.isEmpty()) {
                return; // no room left near the boss
            }
            world.spawn(new Hatchling(free.get()));
        }
    }

    @Override
    public double duration(int phase) {
        return 1.0;
    }

    @Override
    public boolean makesVulnerable() {
        return false;
    }

    static long aliveHatchlings(GameWorld world) {
        return world.entities(EntityKind.ENEMY).stream().filter(e -> e instanceof Hatchling).count();
    }
}
