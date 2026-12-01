package nangorblast.bomb;

import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;

/**
 * Draws one tile of an {@link Explosion}. An entity has one position, so the blast places one
 * marker per tile and removes them when it ends. A marker does nothing by itself.
 */
final class BlastMarker extends Entity {

    BlastMarker(Position position) {
        super(position);
    }

    @Override
    public EntityKind kind() {
        return EntityKind.EFFECT;
    }

    @Override
    public SpriteId sprite() {
        return SpriteId.EXPLOSION;
    }

    @Override
    public void update(double dt, GameWorld world) {
        // Removed by its explosion.
    }
}
