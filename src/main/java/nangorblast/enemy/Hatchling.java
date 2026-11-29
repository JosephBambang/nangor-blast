package nangorblast.enemy;

import java.util.List;

import nangorblast.core.Position;

/**
 * A small enemy summoned by Mantis's Spiderling (F05.3.5): one health, always walks toward the
 * player, and costs a life on contact like any Normal Enemy.
 *
 * <p>Two choices the spec leaves open (PRD pending decisions):
 * <ul>
 *   <li>#9: it gives {@link #SCORE_VALUE} points, so summoned Hatchlings cannot be farmed for score.</li>
 *   <li>#4: it is not required for a win; the map is cleared by the 5 Normal Enemies and Mantis.</li>
 * </ul>
 */
public class Hatchling extends NormalEnemy {

    /** Points for defeating a Hatchling (PRD pending #9). */
    public static final int SCORE_VALUE = 0;

    public Hatchling(Position position) {
        super(position, new ChaseBehavior(new PatrolBehavior(List.of(position)), ChaseBehavior.UNLIMITED_RANGE),
                BASE_SPEED, SCORE_VALUE);
    }

    /** PRD pending #4: Hatchlings do not block the win. */
    @Override
    public boolean requiredForWin() {
        return false;
    }
}
