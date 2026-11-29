package nangorblast.enemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.Position;
import nangorblast.core.event.Events;
import nangorblast.core.fake.FakeWorld;

/** E-05: Spiderling with its Hatchlings, and Wall Crawl (F05.3.5). */
class MantisSummonAndCrawlTest {

    private static final String[] ROOM = {
            "###########",
            "#.........#",
            "#.........#",
            "#.........#",
            "#.........#",
            "#.........#",
            "###########",
    };
    private static final Arena ARENA = new Arena(1, 1, 9, 5);
    private static final Position CENTER = new Position(5, 3);

    private static void run(FakeWorld world, double seconds) {
        for (int i = 0; i < Math.round(seconds * 10); i++) {
            world.tick(0.1);
        }
    }

    private static void toPhaseTwo(Mantis boss, FakeWorld world) {
        boss.vulnerable = true;
        for (int i = 0; i < 4; i++) {
            boss.onHit(DamageSource.of(DamageKind.EXPLOSION, 100 + i), world);
        }
        boss.vulnerable = false;
    }

    private static List<Entity> hatchlings(FakeWorld world) {
        return world.entities(EntityKind.ENEMY).stream().filter(e -> e instanceof Hatchling).toList();
    }

    // ---- Hatchling -------------------------------------------------------------------------

    @Test
    void hatchlingIsAWeakEnemyThatIsNotNeededToWin() {
        Hatchling h = new Hatchling(CENTER);
        assertEquals(1, h.health());
        assertEquals(Hatchling.SCORE_VALUE, h.scoreValue());
        assertFalse(h.requiredForWin());
        assertTrue(h.dealsContactDamage());
        assertEquals(ChaseBehavior.UNLIMITED_RANGE,
                assertInstanceOf(ChaseBehavior.class, h.behavior()).detectionRange());
    }

    @Test
    void hatchlingChasesThePlayerFromAnywhere() {
        FakeWorld world = FakeWorld.of(ROOM);
        world.addPlayer(new TestPlayer(new Position(9, 5)));
        Hatchling h = new Hatchling(new Position(1, 1));
        world.spawn(h);

        int before = h.position().manhattan(new Position(9, 5));
        world.tick(1.0 / h.speed());
        assertEquals(ChaseState.CHASE, ((ChaseBehavior) h.behavior()).state());
        assertEquals(before - 1, h.position().manhattan(new Position(9, 5)));
    }

    @Test
    void hatchlingDiesToAnExplosion() {
        FakeWorld world = FakeWorld.of(ROOM);
        Hatchling h = new Hatchling(CENTER);
        world.spawn(h);
        world.damageAt(CENTER, DamageSource.of(DamageKind.EXPLOSION, 1));
        assertFalse(h.isActive());
        assertEquals(Hatchling.SCORE_VALUE, world.published(Events.EnemyDefeated.class).get(0).scoreValue());
    }

    // ---- Spiderling ------------------------------------------------------------------------

    @Test
    void spiderlingSummonsThreeHatchlingsNextToTheBoss() {
        FakeWorld world = FakeWorld.of(ROOM);
        Mantis boss = new Mantis(CENTER, ARENA);
        world.spawn(boss);

        new Spiderling().execute(boss, world);

        List<Entity> summoned = hatchlings(world);
        assertEquals(Spiderling.SUMMONS, summoned.size());
        for (Entity h : summoned) {
            assertEquals(1, h.position().manhattan(CENTER), "on a free tile next to the boss");
        }
        assertEquals(3, summoned.stream().map(Entity::position).distinct().count());
    }

    @Test
    void spiderlingSummonsFourInPhaseTwo() {
        FakeWorld world = FakeWorld.of(ROOM);
        Mantis boss = new Mantis(CENTER, ARENA);
        world.spawn(boss);
        toPhaseTwo(boss, world);

        new Spiderling().execute(boss, world);

        assertEquals(Spiderling.SUMMONS_PHASE_TWO, hatchlings(world).size());
    }

    @Test
    void spiderlingWaitsWhileTooManyHatchlingsAreAlive() {
        FakeWorld world = FakeWorld.of(ROOM);
        Mantis boss = new Mantis(CENTER, ARENA);
        world.spawn(boss);
        Spiderling spiderling = new Spiderling();

        assertTrue(spiderling.canUse(boss, world));
        toPhaseTwo(boss, world);
        spiderling.execute(boss, world);
        assertFalse(spiderling.canUse(boss, world));
        assertFalse(spiderling.makesVulnerable());
    }

    // ---- Wall Crawl ------------------------------------------------------------------------

    @Test
    void crawlEndsOnAWallTileFarAwayInsideTheArena() {
        FakeWorld world = FakeWorld.of(ROOM);
        world.addPlayer(new TestPlayer(new Position(1, 1)));
        WallCrawl crawl = new WallCrawl(new ScytheSwipe());
        Mantis boss = new Mantis(CENTER, ARENA, List.of(crawl));
        world.spawn(boss);

        assertTrue(crawl.canUse(boss, world));
        crawl.aim(boss, world);
        List<Position> path = crawl.path();
        Position end = path.get(path.size() - 1);
        assertTrue(end.manhattan(CENTER) >= WallCrawl.MIN_DISTANCE);
        assertTrue(end.x() == 1 || end.x() == 9 || end.y() == 1 || end.y() == 5, "touches the wall: " + end);
        Position previous = CENTER;
        for (Position p : path) {
            assertEquals(1, previous.manhattan(p), "adjacent steps");
            assertTrue(ARENA.contains(p));
            previous = p;
        }
    }

    @Test
    void crawlDealsNoContactDamageUntilItArrives() {
        FakeWorld world = FakeWorld.of(ROOM);
        world.addPlayer(new TestPlayer(new Position(1, 1)));
        WallCrawl crawl = new WallCrawl(new ScytheSwipe());
        Mantis boss = new Mantis(CENTER, ARENA, List.of(crawl));
        world.spawn(boss);

        world.tick(0.1);
        run(world, BossEnemy.FIRST_ATTACK_DELAY + BossEnemy.WARNING_SECONDS);
        assertEquals(AttackPhase.ATTACKING, boss.attackPhase());
        assertFalse(boss.dealsContactDamage());
        Position end = crawl.path().get(crawl.path().size() - 1);

        run(world, 1.0);
        assertEquals(end, boss.position());
        assertTrue(boss.dealsContactDamage());
        assertEquals(AttackPhase.COOLDOWN, boss.attackPhase());
        assertFalse(boss.isVulnerable());
    }

    @Test
    void crawlStopsBeforeAnEnemyThatStepsIntoThePath() {
        FakeWorld world = FakeWorld.of("#######", "#.....#", "#######");
        world.addPlayer(new TestPlayer(new Position(1, 1)));
        Mantis boss = new Mantis(new Position(1, 1), new Arena(1, 1, 5, 1), List.of(new WallCrawl(new ScytheSwipe())));
        world.spawn(boss);

        world.tick(0.1);
        run(world, BossEnemy.FIRST_ATTACK_DELAY);
        assertEquals(AttackPhase.WARNING, boss.attackPhase());
        world.spawn(new NormalEnemy(new Position(3, 1), new PatrolBehavior(List.of(new Position(3, 1)))));
        run(world, BossEnemy.WARNING_SECONDS + 1.0);

        assertEquals(AttackPhase.COOLDOWN, boss.attackPhase());
        assertEquals(new Position(2, 1), boss.position());
    }

    @Test
    void crawlIsFollowedByAScytheSwipeInPhaseTwo() {
        FakeWorld world = FakeWorld.of(ROOM);
        world.addPlayer(new TestPlayer(new Position(1, 1)));
        ScytheSwipe scythe = new ScytheSwipe();
        WallCrawl crawl = new WallCrawl(scythe);
        Mantis boss = new Mantis(CENTER, ARENA, List.of(crawl));
        world.spawn(boss);
        toPhaseTwo(boss, world);

        world.tick(0.1);
        run(world, BossEnemy.FIRST_ATTACK_DELAY + BossEnemy.WARNING_SECONDS + 1.0);
        assertEquals(AttackPhase.WARNING, boss.attackPhase());
        assertEquals(scythe, boss.attackPattern());
        assertNotEquals(CENTER, boss.position());
    }

    @Test
    void mantisHasAllFourAttacks() {
        Mantis boss = new Mantis(CENTER, ARENA);
        assertEquals(4, boss.attacks().size());
        assertTrue(boss.attacks().stream().anyMatch(a -> a instanceof Spiderling));
        assertTrue(boss.attacks().stream().anyMatch(a -> a instanceof WallCrawl));
    }

    @Test
    void fullFightOnWhiteGlacierRunsWithoutErrors() {
        FakeWorld world = FakeWorld.of(
                "##############",
                "#...I...D....X",
                "#.##I##.##...#",
                "#...I....I...#",
                "###.###.###..#",
                "#D..I...D....#",
                "#.##.###.##..#",
                "#...I........#",
                "#...D....I...#",
                "##############");
        TestPlayer player = new TestPlayer(new Position(7, 7));
        world.addPlayer(player);
        Mantis boss = new Mantis(new Position(9, 7), DefaultEnemyFactory.WHITE_GLACIER_ARENA);
        world.spawn(boss);
        toPhaseTwo(boss, world);

        run(world, 60);

        assertTrue(boss.isActive());
        assertTrue(DefaultEnemyFactory.WHITE_GLACIER_ARENA.contains(boss.position()), "stayed in the arena");
        assertTrue(hatchlings(world).size() <= Spiderling.MAX_ALIVE + Spiderling.SUMMONS_PHASE_TWO);
    }
}
