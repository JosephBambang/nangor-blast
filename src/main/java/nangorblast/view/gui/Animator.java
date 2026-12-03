package nangorblast.view.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.EntityView;
import nangorblast.core.GameSnapshot.Screen;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;

/**
 * Turns the tile-by-tile positions of the snapshots into smooth movement. An entity that moved
 * to the next tile glides there, and Mantis leaps in an arc when it jumps; an entity that appeared
 * or respawned is placed at once. The clock runs only during play, so pausing also freezes the
 * picture (F09.5). Only the drawing is delayed by a glide; the rules always use the tile in the
 * snapshot.
 */
final class Animator {

    /** Longest glide in seconds. Short, so a slow enemy is not drawn far behind its real tile. */
    static final double MAX_GLIDE = 0.25;
    /** Mantis moves only during attacks, several tiles within a second. */
    static final double BOSS_GLIDE = 0.12;
    /** Duration and height in pixels of Mantis's leap (Jump Slam, F05.3.5). */
    static final double LEAP_SECONDS = 0.25;
    static final double LEAP_HEIGHT = 46;
    /** A longer gap between two frames, for example a moved window, counts as this much. */
    private static final double MAX_FRAME = 0.1;

    private static final class Track {
        private double fromX;
        private double fromY;
        private Position to;
        private double start;
        private double seconds;
        private boolean leap;
        private final double born;

        Track(Position at, double now) {
            fromX = at.x();
            fromY = at.y();
            to = at;
            born = now;
        }
    }

    private final Map<Long, Track> tracks = new HashMap<>();
    private double clock;
    private double lastNow = Double.NaN;

    /** Takes over a snapshot; {@code now} is the time of the frame in seconds. */
    void update(GameSnapshot s, double now) {
        if (!Double.isNaN(lastNow) && s.screen() == Screen.GAME) {
            clock += Math.min(MAX_FRAME, Math.max(0, now - lastNow));
        }
        lastNow = now;
        Set<Long> present = s.entities().stream().map(EntityView::id).collect(Collectors.toSet());
        tracks.keySet().retainAll(present);
        for (EntityView e : s.entities()) {
            Track track = tracks.get(e.id());
            boolean far = track != null && track.to.manhattan(e.position()) > 1;
            if (track == null || far && !isBoss(e)) {
                tracks.put(e.id(), new Track(e.position(), clock));
            } else if (!track.to.equals(e.position())) {
                double x = x(e);
                double y = y(e);
                track.fromX = x;
                track.fromY = y;
                track.to = e.position();
                track.start = clock;
                track.leap = far;
                track.seconds = far ? LEAP_SECONDS : glideSeconds(e);
            }
        }
    }

    private static double glideSeconds(EntityView e) {
        if (isBoss(e)) {
            return BOSS_GLIDE;
        }
        return e.speed() > 0 ? Math.min(MAX_GLIDE, 1 / e.speed()) : 0;
    }

    private static boolean isBoss(EntityView e) {
        return e.sprite() == SpriteId.BOSS || e.sprite() == SpriteId.BOSS_VULNERABLE;
    }

    /** How high above the ground {@code e} is drawn, in pixels; only a leap lifts it. */
    double height(EntityView e) {
        Track t = tracks.get(e.id());
        return t == null || !t.leap ? 0 : LEAP_HEIGHT * Math.sin(Math.PI * progress(t));
    }

    /** Column where {@code e} is drawn, in tiles; between two columns while it moves. */
    double x(EntityView e) {
        Track t = tracks.get(e.id());
        return t == null ? e.position().x() : t.fromX + (t.to.x() - t.fromX) * progress(t);
    }

    /** Row where {@code e} is drawn, in tiles. */
    double y(EntityView e) {
        Track t = tracks.get(e.id());
        return t == null ? e.position().y() : t.fromY + (t.to.y() - t.fromY) * progress(t);
    }

    boolean isMoving(EntityView e) {
        Track t = tracks.get(e.id());
        return t != null && progress(t) < 1;
    }

    /** Seconds since {@code e} appeared. */
    double age(EntityView e) {
        Track t = tracks.get(e.id());
        return t == null ? 0 : clock - t.born;
    }

    private double progress(Track t) {
        return t.seconds <= 0 ? 1 : Math.min(1, (clock - t.start) / t.seconds);
    }

    /** Seconds of play so far; stands still while the game is paused. */
    double clock() {
        return clock;
    }
}
