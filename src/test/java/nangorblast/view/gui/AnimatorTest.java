package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import nangorblast.core.Direction;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.EntityView;
import nangorblast.core.GameSnapshot.Screen;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;

/** Smooth movement of the JavaFX view (B01). Needs no JavaFX toolkit. */
class AnimatorTest {

    private static final double FRAME = 1.0 / 60;

    private final Animator animator = new Animator();
    private double now = 10;

    @Test
    void anEntityAppearsOnItsTile() {
        EntityView e = player(3, 2);
        show(e);
        assertEquals(3, animator.x(e));
        assertEquals(2, animator.y(e));
        assertFalse(animator.isMoving(e));
    }

    @Test
    void aStepGlidesAndEndsExactlyOnTheNextTile() {
        show(player(3, 2));
        EntityView next = player(4, 2);
        show(next);
        double before = animator.x(next);
        assertTrue(before < 3.2, "starts at the old tile: " + before);
        assertTrue(animator.isMoving(next));
        for (int i = 0; i < 5; i++) {
            show(next);
            assertTrue(animator.x(next) > before, "keeps moving forward");
            before = animator.x(next);
        }
        wait(0.3, next);
        assertEquals(4, animator.x(next));
        assertFalse(animator.isMoving(next));
    }

    @Test
    void aGlideNeverTakesLongerThanAStepOrTheLimit() {
        for (double speed : new double[] {1, 2, 4, 8}) {
            EntityView from = new EntityView(9, SpriteId.ENEMY, new Position(1, 1), Direction.DOWN, speed);
            EntityView to = new EntityView(9, SpriteId.ENEMY, new Position(1, 2), Direction.DOWN, speed);
            show(from);
            wait(1, from);
            show(to);
            wait(Math.min(1 / speed, Animator.MAX_GLIDE) + FRAME, to);
            assertFalse(animator.isMoving(to), "speed " + speed);
        }
    }

    @Test
    void aNewStepDuringAGlideContinuesFromWhereTheEntityIsDrawn() {
        show(player(3, 2));
        EntityView second = player(4, 2);
        show(second);
        wait(0.1, second);
        double drawn = animator.x(second);
        EntityView third = player(5, 2);
        show(third);
        assertTrue(Math.abs(animator.x(third) - drawn) < 0.15, "no jump: " + drawn + " to " + animator.x(third));
    }

    @Test
    void respawnsAndJumpsAreNotGlides() {
        show(player(9, 7));
        EntityView respawned = player(1, 1);
        show(respawned);
        assertEquals(1, animator.x(respawned));
        assertFalse(animator.isMoving(respawned));
    }

    @Test
    void mantisLeapsInAnArcAndLandsExactly() {
        wait(1, boss(9, 7));
        assertEquals(0, animator.height(boss(9, 7)));
        EntityView landing = boss(6, 5);
        show(landing);
        assertTrue(animator.x(landing) > 8, "starts where it stood");
        wait(Animator.LEAP_SECONDS / 2, landing);
        assertTrue(animator.height(landing) > Animator.LEAP_HEIGHT * 0.8, "highest in the middle");
        wait(Animator.LEAP_SECONDS, landing);
        assertEquals(6, animator.x(landing));
        assertEquals(5, animator.y(landing));
        assertEquals(0, animator.height(landing), 1e-6);
    }

    @Test
    void onlyALeapLiftsAFigure() {
        wait(1, boss(9, 7));
        EntityView crawling = boss(8, 7);
        show(crawling);
        wait(Animator.BOSS_GLIDE / 2, crawling);
        assertTrue(animator.isMoving(crawling));
        assertEquals(0, animator.height(crawling), "Wall Crawl stays on the ground");
        show(player(9, 7));
        EntityView respawned = player(1, 1);
        show(respawned);
        assertEquals(0, animator.height(respawned));
    }

    @Test
    void pauseFreezesTheGlideAndTheClock() {
        show(player(3, 2));
        EntityView next = player(4, 2);
        show(next);
        double x = animator.x(next);
        double clock = animator.clock();
        for (int i = 0; i < 60; i++) {
            now += FRAME;
            animator.update(snapshot(Screen.PAUSE, next), now);
        }
        assertEquals(x, animator.x(next), "F09.5");
        assertEquals(clock, animator.clock());
        show(next);
        assertTrue(animator.x(next) - x < 0.2, "continues from there after the pause");
    }

    @Test
    void aLongFrameDoesNotSkipTheAnimation() {
        show(player(3, 2));
        now += 5;
        double clock = animator.clock();
        animator.update(snapshot(Screen.GAME, player(3, 2)), now);
        assertTrue(animator.clock() - clock <= 0.1 + 1e-9);
    }

    @Test
    void anEntityThatLeftIsForgotten() {
        show(player(3, 2));
        wait(1, player(3, 2));
        assertTrue(animator.age(player(3, 2)) > 0.9);
        show();
        assertEquals(0, animator.age(player(3, 2)));
        assertEquals(4, animator.x(player(4, 2)), "unknown entities are drawn on their tile");
    }

    private void wait(double seconds, EntityView e) {
        for (int i = 0; i < Math.ceil(seconds / FRAME); i++) {
            show(e);
        }
    }

    private void show(EntityView... entities) {
        now += FRAME;
        animator.update(snapshot(Screen.GAME, entities), now);
    }

    private static EntityView boss(int x, int y) {
        return new EntityView(2, SpriteId.BOSS, new Position(x, y), Direction.DOWN, 1);
    }

    private static EntityView player(int x, int y) {
        return new EntityView(1, SpriteId.PLAYER, new Position(x, y), Direction.RIGHT, 4);
    }

    private static GameSnapshot snapshot(Screen screen, EntityView... entities) {
        return new GameSnapshot(1, GameState.PLAYING, screen, 0, 0, List.of(), List.of(), List.of(entities), List.of(),
                Optional.empty(), 0, 0, "", List.of(), 0, List.of(), "", false);
    }
}
