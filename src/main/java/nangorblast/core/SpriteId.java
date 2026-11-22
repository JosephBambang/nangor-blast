package nangorblast.core;

/**
 * What a cell shows. Views map each value to the glyph and color in {@code doc/DESIGN.md}.
 * {@link #layer()} decides which sprite wins when several share a tile: higher is drawn on top
 * (DESIGN.md draw order: warning or explosion, player, boss, enemy, bomb, power-up, tile).
 */
public enum SpriteId {
    FLOOR(0),
    WALL(0),
    DESTRUCTIBLE(0),
    REINFORCED(0),
    ICE(0),
    EXIT(0),
    POWERUP_BOMB(1),
    POWERUP_FIRE(1),
    POWERUP_SPEED(1),
    POWERUP_REMOTE(1),
    POWERUP_HEART(1),
    // One sprite per BombType: each bomb type must look different (F02.3 #10).
    BOMB_NORMAL(2),
    BOMB_PUMPED(2),
    BOMB_REMOTE(2),
    ENEMY(3),
    BOSS(4),
    BOSS_VULNERABLE(4),
    PLAYER(5),
    PLAYER_INVULNERABLE(5),
    PLAYER_TWO(5),
    PLAYER_TWO_INVULNERABLE(5),
    WARNING(6),
    EXPLOSION(6);

    private final int layer;

    SpriteId(int layer) {
        this.layer = layer;
    }

    public int layer() {
        return layer;
    }
}
