package nangorblast.core;

/**
 * One cell of the map: floor, block, Ice Tile, exit, and so on. Behavior lives in the tile
 * so that movement and explosion code never test for concrete tile classes.
 */
public interface Tile {

    /** Whether players and enemies may stand on this tile. */
    boolean isWalkable();

    /** How this tile reacts to an explosion from {@code source}. Must not change state. */
    TileReaction onExplosion(DamageSource source);

    /** What happens to {@code entity} after it enters this tile. */
    MoveEffect onEnter(Entity entity);

    SpriteId sprite();

    /** The tile that replaces this one after it is destroyed; a block usually becomes floor. */
    default Tile afterDestroyed() {
        return this;
    }
}
