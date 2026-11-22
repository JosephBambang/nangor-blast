package nangorblast.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.core.SpriteId;

class PaletteTest {

    @Test
    void glyphsFollowTheSpecLegend() {
        // F07.2 legend, plus the group's additions in DESIGN.md (o O @ bombs, Q player two).
        Map<SpriteId, Character> legend = Map.ofEntries(
                Map.entry(SpriteId.WALL, '#'), Map.entry(SpriteId.DESTRUCTIBLE, 'D'),
                Map.entry(SpriteId.REINFORCED, 'R'), Map.entry(SpriteId.FLOOR, '.'),
                Map.entry(SpriteId.PLAYER, 'P'), Map.entry(SpriteId.ENEMY, 'E'), Map.entry(SpriteId.BOSS, 'B'),
                Map.entry(SpriteId.EXIT, 'X'), Map.entry(SpriteId.ICE, 'I'), Map.entry(SpriteId.EXPLOSION, '*'),
                Map.entry(SpriteId.WARNING, '!'), Map.entry(SpriteId.POWERUP_BOMB, '+'),
                Map.entry(SpriteId.POWERUP_FIRE, 'f'), Map.entry(SpriteId.POWERUP_SPEED, 's'),
                Map.entry(SpriteId.POWERUP_REMOTE, 'r'), Map.entry(SpriteId.POWERUP_HEART, 'h'),
                Map.entry(SpriteId.BOMB_NORMAL, 'o'), Map.entry(SpriteId.BOMB_PUMPED, 'O'),
                Map.entry(SpriteId.BOMB_REMOTE, '@'), Map.entry(SpriteId.PLAYER_TWO, 'Q'));
        legend.forEach((sprite, glyph) -> assertEquals(glyph, Palette.style(sprite).glyph(), sprite.name()));
    }

    @Test
    void eachBombTypeLooksDifferent() {
        // F02.3 #10: every bomb type has its own visual, by glyph and by color.
        List<Palette.Style> bombs = List.of(Palette.style(SpriteId.BOMB_NORMAL),
                Palette.style(SpriteId.BOMB_PUMPED), Palette.style(SpriteId.BOMB_REMOTE));
        assertEquals(3, bombs.stream().map(Palette.Style::glyph).distinct().count(), "glyphs");
        assertEquals(3, bombs.stream().map(Palette.Style::foreground).distinct().count(), "colors");
    }

    @Test
    void bombGlyphsDoNotReuseAnotherSpritesGlyph() {
        Set<SpriteId> bombs = EnumSet.of(SpriteId.BOMB_NORMAL, SpriteId.BOMB_PUMPED, SpriteId.BOMB_REMOTE);
        for (SpriteId bomb : bombs) {
            for (SpriteId other : EnumSet.complementOf(EnumSet.copyOf(bombs))) {
                assertNotEquals(Palette.style(other).glyph(), Palette.style(bomb).glyph(), bomb + " vs " + other);
            }
        }
    }

    @Test
    void everySpriteHasAValidStyle() {
        for (SpriteId sprite : SpriteId.values()) {
            Palette.Style style = Palette.style(sprite);
            assertNotNull(style);
            assertEquals(3, Palette.rgb(style.foreground()).length);
            assertEquals(3, Palette.rgb(style.background()).length);
        }
    }

    @Test
    void stateChangesAreVisibleWithoutColor() {
        // DESIGN.md: a vulnerable boss inverts the cell.
        assertNotEquals(Palette.style(SpriteId.BOSS).background(), Palette.style(SpriteId.BOSS_VULNERABLE).background());
    }
}
