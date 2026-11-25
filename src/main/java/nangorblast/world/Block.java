package nangorblast.world;

import java.util.Objects;

import nangorblast.core.Entity;
import nangorblast.core.MoveEffect;
import nangorblast.core.Position;
import nangorblast.core.Tile;

/**
 * A map object that blocks movement and explosions while it is on the map (F04). Each
 * subclass decides how it reacts to an explosion and what it leaves behind.
 */
public abstract class Block implements Tile {

    // F04.1 attributes
    private final Position position;
    private boolean active;

    protected Block(Position position) {
        this.position = Objects.requireNonNull(position, "position");
        this.active = true;
    }

    public Position position() {
        return position;
    }

    /** Whether the block is still on the map (F04.1 {@code active}). */
    public boolean isActive() {
        return active;
    }

    /** Removes the block from the map and returns the walkable floor that replaces it (F04.2.2 #4, F04.2.3 #4). */
    protected final Tile breakIntoFloor() {
        active = false;
        return new FloorTile();
    }

    /** A block stops players and enemies (F04.2.1 #1, F04.2.2 #1, F04.2.3 #3) and cannot hold a bomb (F04.2.1 #3). */
    @Override
    public boolean isWalkable() {
        return false;
    }

    @Override
    public MoveEffect onEnter(Entity entity) {
        return MoveEffect.NONE;
    }
}
