package nangorblast.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

/** The four modes of the BXX creativity bonus. Hard is the game of the spec. */
class DifficultyTest {

    @Test
    void hardIsTheSpecGame() {
        Difficulty hard = Difficulty.HARD;
        assertEquals(1.0, hard.enemySpeedShare());
        assertEquals(8, hard.scaledHealth(8));
        assertFalse(hard.invulnerable());
        assertTrue(hard.timed());
    }

    @Test
    void easyAndMediumWeakenTheEnemies() {
        assertEquals(0.5, Difficulty.EASY.enemySpeedShare());
        assertEquals(4, Difficulty.EASY.scaledHealth(8));
        assertEquals(0.75, Difficulty.MEDIUM.enemySpeedShare());
        assertEquals(6, Difficulty.MEDIUM.scaledHealth(8));
        for (Difficulty d : List.of(Difficulty.EASY, Difficulty.MEDIUM)) {
            assertFalse(d.invulnerable(), d.name());
            assertTrue(d.timed(), d.name());
        }
    }

    @Test
    void creativeKeepsTheEnemiesAndTakesAwayDamageAndTime() {
        Difficulty creative = Difficulty.CREATIVE;
        assertEquals(1.0, creative.enemySpeedShare());
        assertEquals(8, creative.scaledHealth(8));
        assertTrue(creative.invulnerable());
        assertFalse(creative.timed());
    }

    @Test
    void healthNeverDropsBelowOne() {
        assertEquals(1, Difficulty.EASY.scaledHealth(1));
        assertEquals(1, Difficulty.MEDIUM.scaledHealth(1));
    }

    @Test
    void theMenuOrderEndsWithTheDefault() {
        assertEquals(List.of(Difficulty.CREATIVE, Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD),
                List.of(Difficulty.values()));
        assertEquals(Difficulty.HARD, Difficulty.DEFAULT);
        assertEquals("CREATIVE", Difficulty.CREATIVE.label());
    }

    @Test
    void oldSnapshotsPlayHard() {
        GameSnapshot s = new GameSnapshot(1, GameState.MENU, GameSnapshot.Screen.MAIN_MENU, 0, 0, List.of(), List.of(),
                Optional.empty(), 0, 0, "", List.of(), 0, List.of(), "", false);
        assertEquals(Difficulty.HARD, s.difficulty());
    }
}
