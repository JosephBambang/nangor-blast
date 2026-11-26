package nangorblast.enemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import nangorblast.core.Grid;
import nangorblast.core.Position;
import nangorblast.core.Tile;
import nangorblast.core.fake.FakeTile;
import nangorblast.core.fake.FakeWorld;

class PatrolBehaviorTest {

    private static Grid<Tile> grid(String... rows) {
        return Grid.of(rows[0].length(), rows.length, p -> FakeTile.fromSymbol(rows[p.y()].charAt(p.x())));
    }

    /** Ticks long enough for exactly one step each time and records where the enemy stands. */
    private static List<Position> walk(FakeWorld world, NormalEnemy enemy, int steps) {
        List<Position> visited = new ArrayList<>();
        for (int i = 0; i < steps; i++) {
            world.tick(1.0 / enemy.speed());
            visited.add(enemy.position());
        }
        return visited;
    }

    @Test
    void walksBackAndForthAlongItsPath() {
        FakeWorld world = FakeWorld.of("#####", "#...#", "#####");
        List<Position> path = List.of(new Position(1, 1), new Position(2, 1), new Position(3, 1));
        NormalEnemy enemy = new NormalEnemy(new Position(1, 1), new PatrolBehavior(path));
        world.spawn(enemy);

        assertEquals(List.of(new Position(2, 1), new Position(3, 1), new Position(2, 1), new Position(1, 1),
                new Position(2, 1)), walk(world, enemy, 5));
    }

    @Test
    void turnsAroundWhenBlocked() {
        FakeWorld world = FakeWorld.of("######", "#....#", "######");
        List<Position> path = List.of(new Position(1, 1), new Position(2, 1), new Position(3, 1), new Position(4, 1));
        NormalEnemy enemy = new NormalEnemy(new Position(2, 1), new PatrolBehavior(path));
        NormalEnemy wall = new NormalEnemy(new Position(3, 1), new PatrolBehavior(List.of(new Position(3, 1))));
        world.spawn(enemy);
        world.spawn(wall);

        world.tick(0.1); // blocked to the right: turns around and waits
        assertEquals(new Position(2, 1), enemy.position());
        world.tick(0.1);
        assertEquals(new Position(1, 1), enemy.position());
    }

    @Test
    void pathFollowsTheLongestStraightLineThroughTheSpawn() {
        Grid<Tile> tiles = grid(
                "#######",
                "#.#####",
                "#.....#",
                "#.#####",
                "#######");
        PatrolBehavior horizontal = PatrolBehavior.alongLongestLine(new Position(3, 2), tiles);
        assertEquals(List.of(new Position(1, 2), new Position(2, 2), new Position(3, 2), new Position(4, 2),
                new Position(5, 2)), horizontal.path());

        PatrolBehavior vertical = PatrolBehavior.alongLongestLine(new Position(1, 1), tiles);
        assertEquals(List.of(new Position(1, 1), new Position(1, 2), new Position(1, 3)), vertical.path());
    }

    @Test
    void iceCountsAsPartOfThePath() {
        PatrolBehavior patrol = PatrolBehavior.alongLongestLine(new Position(1, 1), grid("#####", "#.I.#", "#####"));
        assertEquals(3, patrol.path().size());
    }

    @Test
    void staysStillOnASingleTilePath() {
        FakeWorld world = FakeWorld.of("###", "#.#", "###");
        NormalEnemy enemy = new NormalEnemy(new Position(1, 1),
                PatrolBehavior.alongLongestLine(new Position(1, 1), grid("###", "#.#", "###")));
        world.spawn(enemy);

        world.tick(1.0);
        assertEquals(new Position(1, 1), enemy.position());
    }

    @Test
    void rejectsAPathWithGaps() {
        assertThrows(IllegalArgumentException.class,
                () -> new PatrolBehavior(List.of(new Position(1, 1), new Position(3, 1))));
        assertThrows(IllegalArgumentException.class, () -> new PatrolBehavior(List.of()));
    }
}
