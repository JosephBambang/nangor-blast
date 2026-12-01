package nangorblast.world;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import nangorblast.core.Grid;
import nangorblast.core.InvalidMapException;
import nangorblast.core.MapData;
import nangorblast.core.MapValidator;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;

/**
 * Checks a map against F00.3. {@link #problems} lists everything that is wrong, for the Map
 * Maker; {@link #validate} throws the first one, so the game does not start (F00.3 #7).
 */
public final class MapRulesValidator implements MapValidator {

    @Override
    public void validate(MapData map) throws InvalidMapException {
        List<String> problems = problems(map);
        if (!problems.isEmpty()) {
            throw new InvalidMapException(problems.get(0));
        }
    }

    /** One message per broken rule; empty for a valid map. */
    public List<String> problems(MapData map) {
        List<String> problems = new ArrayList<>();
        checkSize(map, problems);
        checkCounts(map, problems);
        checkSpawns(map, problems);
        if (problems.isEmpty()) { // paths only make sense on a well-formed map
            checkPaths(map, problems);
        }
        return problems;
    }

    /** F00.3 #1. */
    private static void checkSize(MapData map, List<String> problems) {
        Grid<Tile> tiles = map.tiles();
        if (tiles.width() != Rules.MAP_WIDTH || tiles.height() != Rules.MAP_HEIGHT) {
            problems.add("Map must be " + Rules.MAP_WIDTH + "x" + Rules.MAP_HEIGHT + " tiles, got "
                    + tiles.width() + "x" + tiles.height());
        }
    }

    /** F00.3 #2; one player and one boss spawn are guaranteed by {@link MapData}. */
    private static void checkCounts(MapData map, List<String> problems) {
        if (map.enemySpawns().size() != Rules.NORMAL_ENEMY_COUNT) {
            problems.add("Map must have " + Rules.NORMAL_ENEMY_COUNT + " enemy spawns E, got "
                    + map.enemySpawns().size());
        }
        long exits = map.tiles().positions().stream().filter(p -> spriteAt(map, p) == SpriteId.EXIT).count();
        if (exits != 1 || spriteAt(map, map.exit()) != SpriteId.EXIT) {
            problems.add("Map must have exactly one exit X, got " + exits);
        }
    }

    /** F00.3 #3 and #4: distinct spawns on walkable tiles, which also gives one enemy per spawn. */
    private static void checkSpawns(MapData map, List<String> problems) {
        List<Position> spawns = new ArrayList<>(map.enemySpawns());
        spawns.add(map.playerSpawn());
        spawns.add(map.bossSpawn());
        Set<Position> used = new HashSet<>();
        for (Position p : spawns) {
            if (!map.tiles().inBounds(p) || !map.tiles().get(p).isWalkable()) {
                problems.add("Spawn at " + describe(p) + " is not on a walkable tile");
            }
            if (!used.add(p)) {
                problems.add("Two spawns share " + describe(p));
            }
        }
    }

    /** F00.3 #5 and #6: the player can get to every enemy, to the boss, and from each of them to the exit. */
    private static void checkPaths(MapData map, List<String> problems) {
        Reachability reachability = new Reachability(map.tiles().width(), map.tiles().height(), map.tiles()::get);
        Set<Position> reached = reachability.from(map.playerSpawn());
        if (!reached.contains(map.bossSpawn())) {
            problems.add("The player cannot reach the boss at " + describe(map.bossSpawn()));
        }
        if (!reached.contains(map.exit())) {
            problems.add("The player cannot reach the exit at " + describe(map.exit()));
        }
        for (Position enemy : map.enemySpawns()) {
            if (!reached.contains(enemy)) {
                problems.add("The player cannot reach the enemy at " + describe(enemy));
            }
        }
        if (problems.isEmpty()) {
            List<Position> targets = new ArrayList<>(map.enemySpawns());
            targets.add(map.bossSpawn());
            for (Position target : targets) {
                if (!reachability.from(target).contains(map.exit())) {
                    problems.add("The player cannot get from " + describe(target) + " to the exit");
                }
            }
            checkRemoteDetonator(map, reached, problems);
        }
    }

    /** F06.3 #9: a Remote Detonator on the map, or a Destructible Block that can hide one. */
    private static void checkRemoteDetonator(MapData map, Set<Position> reached, List<String> problems) {
        boolean placed = map.items().stream()
                .anyMatch(e -> e.sprite() == SpriteId.POWERUP_REMOTE && reached.contains(e.position()));
        boolean hidden = reached.stream().anyMatch(p -> spriteAt(map, p) == SpriteId.DESTRUCTIBLE);
        if (!placed && !hidden) {
            problems.add("Map needs a reachable Destructible Block D or Remote Detonator r");
        }
    }

    private static SpriteId spriteAt(MapData map, Position p) {
        return map.tiles().get(p).sprite();
    }

    /** Row and column as the spec counts them, from 1. */
    private static String describe(Position p) {
        return "row " + (p.y() + 1) + ", column " + (p.x() + 1);
    }
}
