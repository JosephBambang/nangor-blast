package nangorblast.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import nangorblast.core.EntityKind;
import nangorblast.core.GameSystem;
import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.event.Events;

/**
 * Drops power-ups from Destructible Blocks. It listens for {@code BlockDestroyed} (Observer
 * pattern), so the bomb code does not know power-ups exist.
 *
 * <p>Every block drops with a 30% chance (F06.3 #7, #8), except one block per game that hides a
 * Remote Detonator (F04.2.2 #3), which guarantees that the player can get one (F06.3 #9,
 * PRD decision 5).
 */
public final class PowerUpDropSystem implements GameSystem {

    /** F06.3 #7. */
    public static final double DROP_CHANCE = 0.3;

    @Override
    public void install(GameWorld world) {
        List<Position> blocks = destructibleBlocks(world);
        Position guaranteed = chooseGuaranteed(world, blocks);
        // Reinforced Blocks publish the same event but never drop (F06.3 #7).
        world.events().subscribe(Events.BlockDestroyed.class, event -> {
            if (event.position().equals(guaranteed)) {
                drop(world, event.position(), PowerUpType.REMOTE_DETONATOR);
            } else if (blocks.contains(event.position()) && world.random().nextDouble() < DROP_CHANCE) {
                drop(world, event.position(), randomType(world));
            }
        });
    }

    private static List<Position> destructibleBlocks(GameWorld world) {
        List<Position> blocks = new ArrayList<>();
        for (int y = 0; y < world.height(); y++) {
            for (int x = 0; x < world.width(); x++) {
                Position p = new Position(x, y);
                if (world.tileAt(p).sprite() == SpriteId.DESTRUCTIBLE) {
                    blocks.add(p);
                }
            }
        }
        return blocks;
    }

    /**
     * A random block that a player can reach, or null when the map already has a reachable
     * Remote Detonator or has no such block.
     */
    private static Position chooseGuaranteed(GameWorld world, List<Position> blocks) {
        Reachability reachability = new Reachability(world.width(), world.height(), world::tileAt);
        List<Position> starts = world.players().stream().map(PlayerAgent::position).toList();
        if (starts.isEmpty()) {
            return null;
        }
        Set<Position> reached = reachability.from(starts.get(0));
        boolean alreadyPlaced = world.entities(EntityKind.POWER_UP).stream()
                .anyMatch(e -> e.sprite() == SpriteId.POWERUP_REMOTE && reached.contains(e.position()));
        List<Position> candidates = blocks.stream().filter(reached::contains).toList();
        if (alreadyPlaced || candidates.isEmpty()) {
            return null;
        }
        return candidates.get(world.random().nextInt(candidates.size()));
    }

    /** F06.3 #8: exactly one type, every type equally likely. */
    private static PowerUpType randomType(GameWorld world) {
        PowerUpType[] types = PowerUpType.values();
        return types[world.random().nextInt(types.length)];
    }

    /** The destroyed block is floor by now, so the power-up is on a walkable tile (F06.3 #4). */
    private static void drop(GameWorld world, Position p, PowerUpType type) {
        world.spawn(new PowerUp(p, type));
    }
}
