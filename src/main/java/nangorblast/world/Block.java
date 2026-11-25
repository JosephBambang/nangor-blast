
package nangorblast.world;

import java.util.Objects;

import nangorblast.core.Entity;
import nangorblast.core.MoveEffect;
import nangorblast.core.Position;
import nangorblast.core.Tile;

public abstract class Block implements Tile {

    private final Position position;
    private boolean active;

    protected Block(Position position) {
        this.position = Objects.requireNonNull(position);
        this.active = true;
    }

    public Position position() {
        return position;
    }

    public boolean isActive() {
        return active;
    }

    // Dipanggil oleh subclass ketika block benar-benar dihancurkan.
    protected final void deactivate() {
        active = false;
    }

    @Override
    public boolean isWalkable() {
        return false;
    }

    @Override
    public MoveEffect onEnter(Entity entity) {
        return MoveEffect.NONE;
    }
}
