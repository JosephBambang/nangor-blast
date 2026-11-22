package nangorblast.engine.stub;

import nangorblast.core.DamageSource;
import nangorblast.core.Entity;
import nangorblast.core.MoveEffect;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;
import nangorblast.core.TileReaction;

/**
 * Placeholder tiles until the world stream lands (W-03, W-04). Behavior follows F03.2 and F04
 * closely enough for the skeleton; the real classes replace these.
 */
public enum StubTile implements Tile {
    FLOOR(true, SpriteId.FLOOR),
    WALL(false, SpriteId.WALL),
    DESTRUCTIBLE(false, SpriteId.DESTRUCTIBLE),
    REINFORCED(false, SpriteId.REINFORCED),
    ICE(true, SpriteId.ICE),
    EXIT(true, SpriteId.EXIT);

    private final boolean walkable;
    private final SpriteId sprite;

    StubTile(boolean walkable, SpriteId sprite) {
        this.walkable = walkable;
        this.sprite = sprite;
    }

    @Override
    public boolean isWalkable() {
        return walkable;
    }

    @Override
    public TileReaction onExplosion(DamageSource source) {
        return switch (this) {
            case FLOOR, ICE, EXIT -> TileReaction.CONTINUE;
            case WALL -> TileReaction.STOP;
            case DESTRUCTIBLE -> TileReaction.DESTROY;
            case REINFORCED -> source.breaksReinforced() ? TileReaction.DESTROY : TileReaction.STOP;
        };
    }

    @Override
    public MoveEffect onEnter(Entity entity) {
        return this == ICE ? MoveEffect.SLIDE : MoveEffect.NONE;
    }

    @Override
    public SpriteId sprite() {
        return sprite;
    }

    @Override
    public Tile afterDestroyed() {
        return this == DESTRUCTIBLE || this == REINFORCED ? FLOOR : this;
    }
}
