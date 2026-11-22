package nangorblast.core;

import java.util.List;
import java.util.Objects;

/**
 * A loaded map: tiles plus the spawn data needed by initialization (F00.2). A fresh
 * {@code MapData} is loaded for every new game and every restart, so the engine may mutate
 * {@link #tiles()} (destroyed blocks) without affecting the next game.
 *
 * @param name        display name, for example "White Glacier"
 * @param tiles       the tile grid
 * @param playerSpawn the player's spawn point
 * @param enemySpawns the Normal Enemy spawn points, in map order
 * @param bossSpawn   the boss spawn point
 * @param exit        the exit tile
 * @param items       entities placed by the map itself, for example a fixed Remote Detonator
 */
public record MapData(String name, Grid<Tile> tiles, Position playerSpawn, List<Position> enemySpawns,
                      Position bossSpawn, Position exit, List<Entity> items) {

    public MapData {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(tiles, "tiles");
        Objects.requireNonNull(playerSpawn, "playerSpawn");
        enemySpawns = List.copyOf(enemySpawns);
        Objects.requireNonNull(bossSpawn, "bossSpawn");
        Objects.requireNonNull(exit, "exit");
        items = List.copyOf(items);
    }
}
