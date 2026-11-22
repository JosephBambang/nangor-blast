package nangorblast.engine.stub;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import nangorblast.core.InvalidMapException;
import nangorblast.core.MapData;
import nangorblast.core.MapValidator;
import nangorblast.core.Position;
import nangorblast.core.Rules;

/**
 * Placeholder validator until W-02: checks F00.3 #1, #2, and #4 only. Reachability
 * (#5, #6) is the world stream's job.
 */
public final class StubMapValidator implements MapValidator {

    @Override
    public void validate(MapData map) throws InvalidMapException {
        if (map.tiles().width() != Rules.MAP_WIDTH || map.tiles().height() != Rules.MAP_HEIGHT) {
            throw new InvalidMapException("Map must be " + Rules.MAP_WIDTH + "x" + Rules.MAP_HEIGHT
                    + " tiles, got " + map.tiles().width() + "x" + map.tiles().height());
        }
        if (map.enemySpawns().size() != Rules.NORMAL_ENEMY_COUNT) {
            throw new InvalidMapException("Map must have " + Rules.NORMAL_ENEMY_COUNT
                    + " enemy spawns, got " + map.enemySpawns().size());
        }
        Set<Position> used = new HashSet<>();
        List<Position> spawns = new java.util.ArrayList<>(map.enemySpawns());
        spawns.add(map.playerSpawn());
        spawns.add(map.bossSpawn());
        for (Position p : spawns) {
            if (!map.tiles().get(p).isWalkable()) {
                throw new InvalidMapException("Spawn " + p + " is not on a walkable tile");
            }
            if (!used.add(p)) {
                throw new InvalidMapException("Two spawns share tile " + p);
            }
        }
    }
}
