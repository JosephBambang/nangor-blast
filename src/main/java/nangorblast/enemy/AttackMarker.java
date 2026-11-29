package nangorblast.enemy;

import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;

/**
 * A tile marker drawn by the boss: {@code !} while an attack warns (F05.3.1 rule 4) and the
 * explosion glyph while it is active. It has no behavior; the boss removes it.
 */
public final class AttackMarker extends Entity {

    private final SpriteId sprite;

    public AttackMarker(Position position, SpriteId sprite) {
        super(position);
        this.sprite = sprite;
    }

    @Override
    public EntityKind kind() {
        return EntityKind.EFFECT;
    }

    @Override
    public SpriteId sprite() {
        return sprite;
    }

    @Override
    public void update(double dt, GameWorld world) {
        // Removed by the boss when the warning or the attack ends.
    }
}
