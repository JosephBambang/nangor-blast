package nangorblast.enemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.Position;
import nangorblast.core.fake.FakeWorld;

/** E-04: Scythe Swipe and Jump Slam (F05.3.5) in both phases. */
class MantisAttacksTest {

    private static final String[] OPEN = {
            "#########",
            "#.......#",
            "#.......#",
            "#.......#",
            "#.......#",
            "#.......#",
            "#.......#",
            "#########",
    };
    private static final Arena ARENA = new Arena(1, 1, 7, 6);
    private static final Position CENTER = new Position(4, 3);

    private static Set<Position> set(Position... ps) {
        return new HashSet<>(List.of(ps));
    }

    /** Hits the boss until it reaches phase 2. */
    private static void toPhaseTwo(Mantis boss, FakeWorld world) {
        boss.vulnerable = true;
        for (int i = 0; i < 4; i++) {
            boss.onHit(DamageSource.of(DamageKind.EXPLOSION, 100 + i), world);
        }
        boss.vulnerable = false;
        assertEquals(2, boss.phase());
    }

    private static void run(FakeWorld world, double seconds) {
        for (int i = 0; i < Math.round(seconds * 10); i++) {
            world.tick(0.1);
        }
    }

    // ---- Scythe Swipe ----------------------------------------------------------------------

    @Test
    void scytheHitsThreeTilesSideBySideInFront() {
        FakeWorld world = FakeWorld.of(OPEN);
        Set<Position> area = new HashSet<>(ScytheSwipe.area(CENTER, Direction.RIGHT, 1, world));
        assertEquals(set(new Position(5, 2), new Position(5, 3), new Position(5, 4)), area);
    }

    @Test
    void scytheHitsThreeByTwoInPhaseTwo() {
        FakeWorld world = FakeWorld.of(OPEN);
        Set<Position> area = new HashSet<>(ScytheSwipe.area(CENTER, Direction.UP, 2, world));
        assertEquals(set(new Position(3, 2), new Position(4, 2), new Position(5, 2),
                new Position(3, 1), new Position(4, 1), new Position(5, 1)), area);
    }

    @Test
    void scytheStopsAtABlock() {
        FakeWorld world = FakeWorld.of(
                "#######",
                "#.....#",
                "#..#..#",
                "#.....#",
                "#######");
        // Facing right from (2,2): the middle lane is blocked at once, so neither depth is hit there.
        Set<Position> area = new HashSet<>(ScytheSwipe.area(new Position(2, 2), Direction.RIGHT, 2, world));
        assertEquals(set(new Position(3, 1), new Position(4, 1), new Position(3, 3), new Position(4, 3)), area);
    }

    @Test
    void scytheIsUsedOnlyWhenThePlayerIsInReach() {
        FakeWorld world = FakeWorld.of(OPEN);
        TestPlayer player = new TestPlayer(new Position(5, 4));
        world.addPlayer(player);
        Mantis boss = new Mantis(CENTER, ARENA);
        world.spawn(boss);
        ScytheSwipe scythe = new ScytheSwipe();

        assertTrue(scythe.canUse(boss, world));
        player.moveTo(new Position(6, 3)); // two tiles away: only reachable in phase 2
        assertFalse(scythe.canUse(boss, world));
        toPhaseTwo(boss, world);
        assertTrue(scythe.canUse(boss, world));
    }

    @Test
    void scytheSwingFacesThePlayerAndLeavesTheBossVulnerable() {
        FakeWorld world = FakeWorld.of(OPEN);
        TestPlayer player = new TestPlayer(new Position(4, 2));
        world.addPlayer(player);
        Mantis boss = new Mantis(CENTER, ARENA, List.of(new ScytheSwipe()));
        world.spawn(boss);

        world.tick(0.1);
        run(world, BossEnemy.FIRST_ATTACK_DELAY);
        assertEquals(AttackPhase.WARNING, boss.attackPhase());
        assertEquals(Direction.UP, boss.direction());
        assertEquals(set(new Position(3, 2), new Position(4, 2), new Position(5, 2)), new HashSet<>(boss.targetTiles()));

        run(world, BossEnemy.WARNING_SECONDS + 1.0);
        assertEquals(1, player.hits.size());
        assertEquals(AttackPhase.COOLDOWN, boss.attackPhase());
        assertTrue(boss.isVulnerable());
    }

    // ---- Jump Slam -------------------------------------------------------------------------

    @Test
    void slamJumpsToThePlayerAndHitsThreeByThree() {
        FakeWorld world = FakeWorld.of(OPEN);
        TestPlayer player = new TestPlayer(new Position(2, 5));
        world.addPlayer(player);
        JumpSlam slam = new JumpSlam();
        Mantis boss = new Mantis(CENTER, ARENA, List.of(slam));
        world.spawn(boss);

        world.tick(0.1);
        run(world, BossEnemy.FIRST_ATTACK_DELAY);
        assertEquals(new Position(2, 5), slam.target());
        assertEquals(9, boss.targetTiles().size());

        run(world, BossEnemy.WARNING_SECONDS);
        assertEquals(AttackPhase.ATTACKING, boss.attackPhase());
        assertEquals(1, player.hits.size());
        assertEquals(1, boss.position().chebyshev(new Position(2, 5)), "lands next to the player standing there");

        run(world, 1.0);
        assertTrue(boss.isVulnerable());
    }

    @Test
    void slamTargetIsWhereThePlayerStoodWhenTheWarningStarted() {
        FakeWorld world = FakeWorld.of(OPEN);
        TestPlayer player = new TestPlayer(new Position(2, 5));
        world.addPlayer(player);
        Mantis boss = new Mantis(CENTER, ARENA, List.of(new JumpSlam()));
        world.spawn(boss);

        world.tick(0.1);
        run(world, BossEnemy.FIRST_ATTACK_DELAY);
        player.moveTo(new Position(6, 1)); // runs away during the warning
        run(world, BossEnemy.WARNING_SECONDS + 1.0);

        assertTrue(player.hits.isEmpty());
        assertEquals(new Position(2, 5), boss.position(), "lands on the empty target tile");
    }

    @Test
    void slamHitsFiveByFiveInPhaseTwo() {
        FakeWorld world = FakeWorld.of(OPEN);
        world.addPlayer(new TestPlayer(new Position(4, 3)));
        JumpSlam slam = new JumpSlam();
        Mantis boss = new Mantis(new Position(1, 1), ARENA, List.of(slam));
        world.spawn(boss);
        toPhaseTwo(boss, world);

        slam.aim(boss, world);
        assertEquals(25, slam.targetTiles(boss, world).size());
    }

    @Test
    void slamSkipsBlockTilesAndIsOnlyUsedInsideTheArena() {
        FakeWorld world = FakeWorld.of(OPEN);
        TestPlayer player = new TestPlayer(new Position(1, 1));
        world.addPlayer(player);
        JumpSlam slam = new JumpSlam();
        Mantis boss = new Mantis(CENTER, new Arena(3, 2, 7, 6), List.of(slam));
        world.spawn(boss);

        assertFalse(slam.canUse(boss, world), "player outside the arena");
        player.moveTo(new Position(3, 2));
        assertTrue(slam.canUse(boss, world));

        player.moveTo(new Position(1, 1));
        slam.aim(boss, world);
        assertEquals(4, slam.targetTiles(boss, world).size(), "corner: the 5 wall tiles are not hit");
    }

    @Test
    void mantisHasBothAttacks() {
        Mantis boss = new Mantis(CENTER, ARENA);
        assertTrue(boss.attacks().stream().anyMatch(a -> a instanceof ScytheSwipe));
        assertTrue(boss.attacks().stream().anyMatch(a -> a instanceof JumpSlam));
    }
}
