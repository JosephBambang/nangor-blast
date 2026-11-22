package nangorblast.core;

/** What happens to an entity after it enters a tile. */
public enum MoveEffect {
    /** Nothing; the entity stays on the tile. */
    NONE,
    /** The entity keeps moving in the same direction (Ice Tile, F07.3.4). */
    SLIDE
}
