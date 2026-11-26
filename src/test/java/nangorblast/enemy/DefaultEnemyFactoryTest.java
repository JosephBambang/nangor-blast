package nangorblast.enemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import nangorblast.core.Entity;
import nangorblast.core.Grid;
import nangorblast.core.MapData;
import nangorblast.core.Position;
import nangorblast.core.Tile;
import nangorblast.core.fake.FakeTile;

class DefaultEnemyFactoryTest {

    /** The White Glacier layout (F07.3.4) with spawns replaced by floor. */
    private static final String[] WHITE_GLACIER = {
            "##############",
            "#...I...D....#",
            "#.##I##.##...#",
            "#...I....I...#",
            "###.###.###..#",
            "#D..I...D....#",
            "#.##.###.##..#",
            "#...I........#",
            "#...D....I...#",
            "##############",
    };

    private static final List<Position> SPAWNS = List.of(new Position(11, 2), new Position(2, 3),
            new Position(10, 5), new Position(1, 8), new Position(12, 8));

    private static MapData whiteGlacier() {
        Grid<Tile> tiles = Grid.of(14, 10, p -> FakeTile.fromSymbol(WHITE_GLACIER[p.y()].charAt(p.x())));
        return new MapData("White Glacier", tiles, new Position(1, 1), SPAWNS, new Position(9, 7),
                new Position(12, 1), List.of());
    }

    @Test
    void createsAPatrollingNormalEnemyForEverySpawn() {
        DefaultEnemyFactory factory = new DefaultEnemyFactory();
        MapData map = whiteGlacier();
        for (int i = 0; i < SPAWNS.size(); i++) {
            Entity entity = factory.createNormalEnemy(i, SPAWNS.get(i), map);
            NormalEnemy enemy = assertInstanceOf(NormalEnemy.class, entity);
            assertEquals(SPAWNS.get(i), enemy.position());
            PatrolBehavior patrol = assertInstanceOf(PatrolBehavior.class, enemy.behavior());
            assertTrue(patrol.path().contains(SPAWNS.get(i)));
            assertTrue(patrol.path().size() >= 2, "enemy " + i + " has room to patrol");
        }
    }
}
