package nangorblast.core;

/** How a tile reacts when an explosion reaches it (F03.2 #7-#14). */
public enum TileReaction {
    /** The tile is part of the explosion and the explosion keeps spreading. */
    CONTINUE,
    /** The explosion stops; the tile is not part of the explosion area. */
    STOP,
    /** The block is destroyed and the explosion stops; the tile is not part of the area (F03.2 #8, #9). */
    DESTROY
}
