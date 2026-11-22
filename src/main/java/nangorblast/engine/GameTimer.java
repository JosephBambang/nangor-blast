package nangorblast.engine;

/**
 * The game timer (F00.2 #6). Advanced only by tick delta time, so it stops while the game is
 * paused (F09.5) and never reads the wall clock.
 */
public final class GameTimer {

    private double remaining;

    public GameTimer(double seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("seconds must not be negative: " + seconds);
        }
        this.remaining = seconds;
    }

    public void advance(double dt) {
        remaining = Math.max(0, remaining - dt);
    }

    public double remaining() {
        return remaining;
    }

    /** Whole seconds left, rounded up, so the display shows 0 only when time is really up. */
    public int secondsLeft() {
        return (int) Math.ceil(remaining - 1e-9);
    }

    public boolean isExpired() {
        return remaining <= 0;
    }
}
