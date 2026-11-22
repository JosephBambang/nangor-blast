package nangorblast.core;

/** The five game states (F09.2). */
public enum GameState {
    MENU,
    PLAYING,
    PAUSED,
    WIN,
    LOSE;

    public boolean isOver() {
        return this == WIN || this == LOSE;
    }
}
