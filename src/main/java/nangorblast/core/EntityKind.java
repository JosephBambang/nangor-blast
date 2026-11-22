package nangorblast.core;

/**
 * The broad category of an entity. The engine keeps one collection per kind (F00.1) and
 * updates kinds in declaration order, which follows the game process in F09.3:
 * player action, then the enemy loop, then the bomb and map loop.
 */
public enum EntityKind {
    PLAYER,
    ENEMY,
    BOSS,
    BOMB,
    EXPLOSION,
    POWER_UP,
    /** Short-lived visuals and attack areas, for example a boss warning. */
    EFFECT
}
