package nangorblast.view.cli;

import java.util.ArrayList;
import java.util.List;

import com.googlecode.lanterna.SGR;
import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;

import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.Screen;
import nangorblast.core.GameState;
import nangorblast.core.SpriteId;
import nangorblast.view.HudText;
import nangorblast.view.Palette;

/**
 * Draws a {@link GameSnapshot} with Lanterna, following the DESIGN.md layout: HUD bar, the
 * map with every tile two characters wide, and a message line. Pure drawing on a
 * {@link TextGraphics}, so it can be tested on a virtual terminal.
 */
public final class CliRenderer {

    /** Inner width of the game panel; fits the HUD lines and the 28-column map. */
    static final int PANEL_INNER = 46;
    static final int CELL_WIDTH = 2;

    private static final TextColor BG = color(Palette.BACKGROUND);
    private static final TextColor TEXT = color(Palette.HUD_TEXT);
    private static final TextColor MUTED = color(Palette.HUD_MUTED);
    private static final TextColor DANGER = color(Palette.DANGER);
    private static final TextColor TITLE = color(Palette.ICE);

    public void draw(TextGraphics g, TerminalSize size, GameSnapshot s) {
        fill(g, size);
        switch (s.screen()) {
            case MAIN_MENU -> drawMainMenu(g, size, s);
            case HOW_TO_PLAY -> drawHowToPlay(g, size, s);
            case GAME, PAUSE, GAME_OVER, MAP_EDITOR -> drawGame(g, size, s);
        }
    }

    // ---- screens --------------------------------------------------------------------------

    private void drawMainMenu(TextGraphics g, TerminalSize size, GameSnapshot s) {
        int row = Math.max(1, size.getRows() / 2 - 6 - s.lines().size() / 2);
        String[] logo = {
            "+-------------------------------+",
            "|        N A N G O R            |",
            "|              B L A S T  *     |",
            "+-------------------------------+",
        };
        g.setForegroundColor(TITLE);
        g.enableModifiers(SGR.BOLD);
        for (String line : logo) {
            centered(g, size, row++, line);
        }
        g.disableModifiers(SGR.BOLD);
        g.setForegroundColor(MUTED);
        for (String line : s.lines()) { // the tagline, or the modes in the mode menu (BXX)
            centered(g, size, row++, line);
        }
        row++;
        row = drawOptions(g, size, row, s);
        row++;
        g.setForegroundColor(MUTED);
        centered(g, size, row++, "Press 1-" + s.menuOptions().size() + ", or use Up/Down and Enter");
        drawMessage(g, size, row + 1, s);
    }

    private void drawHowToPlay(TextGraphics g, TerminalSize size, GameSnapshot s) {
        int width = s.lines().stream().mapToInt(String::length).max().orElse(0);
        int col = Math.max(0, (size.getColumns() - width) / 2);
        int row = 1;
        g.setForegroundColor(TITLE);
        g.enableModifiers(SGR.BOLD);
        centered(g, size, row++, s.menuTitle());
        g.disableModifiers(SGR.BOLD);
        row++;
        g.setForegroundColor(TEXT);
        for (String line : s.lines()) {
            if (row >= size.getRows() - 3) {
                break;
            }
            g.putString(col, row++, line);
        }
        row++;
        g.setForegroundColor(MUTED);
        centered(g, size, row++, "Press Enter or Esc to return to the menu");
        drawMessage(g, size, row, s);
    }

    private void drawGame(TextGraphics g, TerminalSize size, GameSnapshot s) {
        List<String> hud = HudText.header(s);
        boolean editing = s.screen() == Screen.MAP_EDITOR;

        int panelWidth = PANEL_INNER + 2;
        int left = Math.max(0, (size.getColumns() - panelWidth) / 2);
        int row = 0;

        border(g, left, row++, panelWidth);
        for (int i = 0; i < hud.size(); i++) {
            boolean status = i == 0;
            g.setForegroundColor(status && HudText.timeIsLow(s) ? DANGER : TEXT);
            panelLine(g, left, row++, hud.get(i));
        }
        border(g, left, row++, panelWidth);

        int mapTop = row;
        int mapLeft = left + 1 + (PANEL_INNER - s.width() * CELL_WIDTH) / 2;
        for (int y = 0; y < s.height(); y++) {
            panelLine(g, left, row, "");
            for (int x = 0; x < s.width(); x++) {
                boolean cursor = editing && s.selectedOption() == y * s.width() + x;
                drawCell(g, mapLeft + x * CELL_WIDTH, row, s.cell(x, y), cursor);
            }
            row++;
        }
        border(g, left, row++, panelWidth);
        g.setBackgroundColor(BG);
        // Map Maker messages name a tile and can be longer than the panel, so they go below it.
        boolean hint = s.message().isEmpty() || editing;
        g.setForegroundColor(!hint && s.messageIsError() ? DANGER : MUTED);
        panelLine(g, left, row++, hint ? HudText.hint(s) : s.message());
        border(g, left, row++, panelWidth);
        if (editing) {
            drawMessage(g, size, row, s);
        } else if (s.screen() != Screen.GAME) {
            drawOverlay(g, left, mapTop, panelWidth, s);
        }
    }

    /** The pause or game-over box over the map (F09.4, F09.5). */
    private void drawOverlay(TextGraphics g, int left, int mapTop, int panelWidth, GameSnapshot s) {
        List<String> body = new ArrayList<>(s.lines());
        int boxWidth = 34;
        int boxLeft = left + (panelWidth - boxWidth) / 2;
        int boxHeight = 2 + 1 + body.size() + s.menuOptions().size() + (body.isEmpty() ? 0 : 1);
        int row = mapTop + Math.max(0, (10 - boxHeight) / 2);

        g.setBackgroundColor(BG);
        g.setForegroundColor(TEXT);
        border(g, boxLeft, row++, boxWidth);
        g.setForegroundColor(s.state() == GameState.LOSE ? DANGER : TITLE);
        g.enableModifiers(SGR.BOLD);
        boxLine(g, boxLeft, row++, boxWidth, center(s.menuTitle(), boxWidth - 2));
        g.disableModifiers(SGR.BOLD);
        g.setForegroundColor(TEXT);
        for (String line : body) {
            boxLine(g, boxLeft, row++, boxWidth, center(line, boxWidth - 2));
        }
        if (!body.isEmpty()) {
            boxLine(g, boxLeft, row++, boxWidth, "");
        }
        for (int i = 0; i < s.menuOptions().size(); i++) {
            boolean selected = i == s.selectedOption();
            String label = center((i + 1) + ". " + s.menuOptions().get(i), boxWidth - 2);
            boxLine(g, boxLeft, row, boxWidth, "");
            menuItem(g, boxLeft + 1, row++, label, selected);
        }
        g.setBackgroundColor(BG);
        g.setForegroundColor(TEXT);
        border(g, boxLeft, row, boxWidth);
    }

    // ---- pieces ---------------------------------------------------------------------------

    private int drawOptions(TextGraphics g, TerminalSize size, int row, GameSnapshot s) {
        for (int i = 0; i < s.menuOptions().size(); i++) {
            String label = "  " + (i + 1) + ". " + s.menuOptions().get(i) + "  ";
            int col = Math.max(0, (size.getColumns() - 22) / 2);
            menuItem(g, col, row++, String.format("%-22s", label), i == s.selectedOption());
        }
        return row;
    }

    /** DESIGN.md menu-item and menu-item-selected (inverted). */
    private void menuItem(TextGraphics g, int col, int row, String text, boolean selected) {
        g.setBackgroundColor(selected ? TEXT : BG);
        g.setForegroundColor(selected ? BG : MUTED);
        g.putString(col, row, text);
        g.setBackgroundColor(BG);
    }

    private void drawMessage(TextGraphics g, TerminalSize size, int row, GameSnapshot s) {
        if (!s.message().isEmpty() && row < size.getRows()) {
            g.setForegroundColor(s.messageIsError() ? DANGER : MUTED);
            centered(g, size, row, s.message());
        }
    }

    /** One tile, two characters wide; the editor cursor inverts it (DESIGN.md editor-cursor). */
    private void drawCell(TextGraphics g, int col, int row, SpriteId sprite, boolean cursor) {
        Palette.Style style = Palette.style(sprite);
        g.setForegroundColor(cursor ? BG : color(style.foreground()));
        g.setBackgroundColor(cursor ? TEXT : color(style.background()));
        g.enableModifiers(SGR.BOLD);
        g.putString(col, row, style.glyph() + " ");
        g.disableModifiers(SGR.BOLD);
        g.setBackgroundColor(BG);
    }

    private void fill(TextGraphics g, TerminalSize size) {
        g.setBackgroundColor(BG);
        g.setForegroundColor(TEXT);
        g.fill(' ');
    }

    private void border(TextGraphics g, int col, int row, int width) {
        g.setBackgroundColor(BG);
        TextColor previous = g.getForegroundColor();
        g.setForegroundColor(MUTED);
        g.putString(col, row, "+" + "-".repeat(width - 2) + "+");
        g.setForegroundColor(previous);
    }

    private void panelLine(TextGraphics g, int left, int row, String text) {
        TextColor previous = g.getForegroundColor();
        g.setForegroundColor(MUTED);
        g.putString(left, row, "|");
        g.putString(left + PANEL_INNER + 1, row, "|");
        g.setForegroundColor(previous);
        g.putString(left + 1, row, String.format("%-" + PANEL_INNER + "s", " " + clip(text, PANEL_INNER - 1)));
    }

    private void boxLine(TextGraphics g, int left, int row, int width, String text) {
        TextColor previous = g.getForegroundColor();
        g.setForegroundColor(MUTED);
        g.putString(left, row, "|");
        g.putString(left + width - 1, row, "|");
        g.setForegroundColor(previous);
        g.putString(left + 1, row, String.format("%-" + (width - 2) + "s", clip(text, width - 2)));
    }

    private static void centered(TextGraphics g, TerminalSize size, int row, String text) {
        if (row < 0 || row >= size.getRows()) {
            return;
        }
        int col = Math.max(0, (size.getColumns() - text.length()) / 2);
        g.putString(col, row, clip(text, size.getColumns()));
    }

    private static String center(String text, int width) {
        String t = clip(text, width);
        int pad = (width - t.length()) / 2;
        return " ".repeat(pad) + t;
    }

    private static String clip(String text, int width) {
        return text.length() <= width ? text : text.substring(0, Math.max(0, width));
    }

    static TextColor color(String hex) {
        int[] c = Palette.rgb(hex);
        return new TextColor.RGB(c[0], c[1], c[2]);
    }
}
