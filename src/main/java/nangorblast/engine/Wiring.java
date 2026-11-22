package nangorblast.engine;

import java.util.List;

import nangorblast.core.EnemyFactory;
import nangorblast.core.Entity;
import nangorblast.core.MapData;
import nangorblast.core.Position;
import nangorblast.engine.stub.StubEnemy;
import nangorblast.engine.stub.StubMapLoader;
import nangorblast.engine.stub.StubMapValidator;
import nangorblast.engine.stub.StubPlayer;

/**
 * The one place that names concrete stream classes. Each stream replaces its stub here when
 * its first task is merged:
 * <ul>
 *   <li>W-01, W-02: {@code StubMapLoader}, {@code StubMapValidator} -> world loader and validator</li>
 *   <li>P-01: {@code StubPlayer::new} -> player factory</li>
 *   <li>E-01, E-03: {@code StubEnemy} -> enemy factory</li>
 *   <li>W-05: add the power-up drop system to {@code systems}</li>
 * </ul>
 */
public final class Wiring {

    private Wiring() {
    }

    public static GameModules defaultModules() {
        EnemyFactory enemies = new EnemyFactory() {
            @Override
            public Entity createNormalEnemy(int index, Position spawn, MapData map) {
                return StubEnemy.normal(spawn);
            }

            @Override
            public Entity createBoss(Position spawn, MapData map) {
                return StubEnemy.boss(spawn);
            }
        };
        return new GameModules(new StubMapLoader(), new StubMapValidator(), StubPlayer::new, enemies, List.of());
    }
}
