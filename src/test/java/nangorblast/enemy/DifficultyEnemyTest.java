package nangorblast.enemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;

import org.junit.jupiter.api.Test;

import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Difficulty;
import nangorblast.core.EntityKind;
import nangorblast.core.Grid;
import nangorblast.core.MapData;
import nangorblast.core.Position;
import nangorblast.core.Tile;
import nangorblast.core.fake.FakeTile;
import nangorblast.core.fake.FakeWorld;

/** Enemies in the four modes (BXX). Hard keeps the values of the spec. */
class DifficultyEnemyTest {

    private static final Position SPAWN = new Position(2, 1);

    private static MapData room() {
        String[] rows = {"#######", "#.....#", "#.....#", "#######"};
        Grid<Tile> tiles = Grid.of(7, 4, p -> FakeTile.fromSymbol(rows[p.y()].charAt(p.x())));
        return new MapData("Room", tiles, new Position(1, 1), List.of(SPAWN), new Position(4, 2),
                new Position(5, 1), List.of());
    }

    @Test
    void normalEnemiesMoveAtTheShareOfTheirSpeed() {
        double[] expected = {2.0, 1.0, 1.5, 2.0};
        for (Difficulty d : Difficulty.values()) {
            NormalEnemy enemy = (NormalEnemy) new DefaultEnemyFactory(d).createNormalEnemy(0, SPAWN, room());
            assertEquals(expected[d.ordinal()], enemy.speed(), d.name());
            assertEquals(1, enemy.health(), "always one hit");
        }
    }

    @Test
    void mantisHealthAndItsSecondPhase() {
        int[] health = {8, 4, 6, 8};
        for (Difficulty d : Difficulty.values()) {
            BossEnemy boss = (BossEnemy) new DefaultEnemyFactory(d).createBoss(new Position(4, 2), room());
            assertEquals(health[d.ordinal()], boss.maxHealth(), d.name());
            assertEquals(health[d.ordinal()], boss.health());
            FakeWorld world = FakeWorld.of("#######", "#.....#", "#.....#", "#######");
            world.spawn(boss);
            for (int hit = 1; boss.health() > health[d.ordinal()] / 2; hit++) {
                boss.vulnerable = true;
                boss.onHit(DamageSource.of(DamageKind.EXPLOSION, hit), world);
            }
            assertEquals(2, boss.phase(), d.name() + ": phase 2 at half health");
        }
    }

    @Test
    void summonedHatchlingsAreSlowedToo() {
        double[] expected = {2.0, 1.0, 1.5, 2.0};
        for (Difficulty d : Difficulty.values()) {
            FakeWorld world = FakeWorld.of("#######", "#.....#", "#.....#", "#######");
            BossEnemy boss = (BossEnemy) new DefaultEnemyFactory(d).createBoss(new Position(3, 1), room());
            world.spawn(boss);
            boss.attacks().stream().filter(a -> a instanceof Spiderling).findFirst().orElseThrow().execute(boss, world);
            List<Hatchling> summoned = world.entities(EntityKind.ENEMY).stream().map(Hatchling.class::cast).toList();
            assertFalse(summoned.isEmpty());
            summoned.forEach(h -> assertEquals(expected[d.ordinal()], h.speed(), d.name()));
        }
    }

    @Test
    void theOldConstructorsStillBuildTheSpecGame() {
        assertEquals(NormalEnemy.BASE_SPEED,
                ((NormalEnemy) new DefaultEnemyFactory().createNormalEnemy(0, SPAWN, room())).speed());
        assertEquals(Mantis.MAX_HEALTH, new Mantis(new Position(4, 2), new Arena(1, 1, 5, 2)).maxHealth());
        assertEquals(NormalEnemy.BASE_SPEED, new Hatchling(SPAWN).speed());
    }
}
