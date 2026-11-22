package nangorblast.core.fake;

import nangorblast.core.DamageSource;
import nangorblast.core.Entity;
import nangorblast.core.MoveEffect;
import nangorblast.core.SpriteId;
import nangorblast.core.Tile;
import nangorblast.core.TileReaction;

/** Simple tiles for {@link FakeWorld}, following F03.2 and F04. */
public enum FakeTile implements Tile {
    FLOOR('.', true, SpriteId.FLOOR),
    WALL('#', false, SpriteId.WALL),
    DESTRUCTIBLE('D', false, SpriteId.DESTRUCTIBLE),
    REINFORCED('R', false, SpriteId.REINFORCED),
    ICE('I', true, SpriteId.ICE),
    EXIT('X', true, SpriteId.EXIT);

    private final char symbol;
    private final boolean walkable;
    private final SpriteId sprite;

    FakeTile(char symbol, boolean walkable, SpriteId sprite) {
        this.symbol = symbol;
        this.walkable = walkable;
        this.sprite = sprite;
    }

    public static FakeTile fromSymbol(char c) {
        for (FakeTile t : values()) {
            if (t.symbol == c) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown fake tile symbol '" + c + "'");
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
