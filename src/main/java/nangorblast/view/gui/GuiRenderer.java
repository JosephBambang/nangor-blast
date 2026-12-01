package nangorblast.view.gui;

import java.util.List;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.Screen;
import nangorblast.core.GameState;
import nangorblast.core.SpriteId;
import nangorblast.view.HudText;
import nangorblast.view.Palette;

/**
 * Draws a {@link GameSnapshot} on a JavaFX canvas with the DESIGN.md tokens: tiles are 48 px
 * squares, entities are rounded shapes carrying their CLI glyph, so the game reads the same
 * with or without color. Runs on the JavaFX application thread.
 */
final class GuiRenderer {

    static final double TILE = 48;
    static final double PAD = 16;
    static final double HUD_LINE = 22;
    static final int MAP_COLUMNS = 14;
    static final int MAP_ROWS = 10;
    static final double WIDTH = MAP_COLUMNS * TILE + 2 * PAD;
    static final double HUD_HEIGHT = 4 * HUD_LINE + PAD;
    static final double HEIGHT = HUD_HEIGHT + MAP_ROWS * TILE + 2 * PAD + HUD_LINE;

    private static final Font TILE_FONT = Font.font("Monospaced", FontWeight.BOLD, 22);
    private static final Font HUD_FONT = Font.font("Monospaced", FontWeight.NORMAL, 16);
    private static final Font TITLE_FONT = Font.font("Monospaced", FontWeight.BOLD, 36);
    private static final Font SUBTITLE_FONT = Font.font("Monospaced", FontWeight.BOLD, 24);

    void draw(GraphicsContext g, GameSnapshot s) {
        g.setFill(color(Palette.BACKGROUND));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setTextBaseline(VPos.CENTER);
        switch (s.screen()) {
            case MAIN_MENU -> drawMainMenu(g, s);
            case HOW_TO_PLAY -> drawHowToPlay(g, s);
            case GAME, PAUSE, GAME_OVER, MAP_EDITOR -> drawGame(g, s);
        }
    }

    private void drawMainMenu(GraphicsContext g, GameSnapshot s) {
        double y = HEIGHT / 2 - 150;
        g.setTextAlign(TextAlignment.CENTER);
        g.setFont(TITLE_FONT);
        g.setFill(color(Palette.ICE));
        g.fillText("NANGOR BLAST", WIDTH / 2, y);
        g.setFont(HUD_FONT);
        g.setFill(color(Palette.HUD_MUTED));
        g.fillText("White Glacier  -  defeat Mantis and escape", WIDTH / 2, y + 44);
        drawOptions(g, s, y + 110);
        g.setFill(color(Palette.HUD_MUTED));
        g.fillText("Press 1-" + s.menuOptions().size() + ", or use Up/Down and Enter", WIDTH / 2,
                y + 130 + s.menuOptions().size() * 40);
        drawMessage(g, s, y + 165 + s.menuOptions().size() * 40);
    }

    private void drawHowToPlay(GraphicsContext g, GameSnapshot s) {
        g.setTextAlign(TextAlignment.CENTER);
        g.setFont(SUBTITLE_FONT);
        g.setFill(color(Palette.ICE));
        g.fillText(s.menuTitle(), WIDTH / 2, PAD + 24);
        g.setTextAlign(TextAlignment.LEFT);
        g.setFont(HUD_FONT);
        g.setFill(color(Palette.HUD_TEXT));
        double y = PAD + 70;
        for (String line : s.lines()) {
            g.fillText(line, PAD + 8, y);
            y += HUD_LINE;
        }
        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(color(Palette.HUD_MUTED));
        g.fillText("Press Enter or Esc to return to the menu", WIDTH / 2, y + HUD_LINE);
        drawMessage(g, s, y + 2 * HUD_LINE + 8);
    }

    private void drawGame(GraphicsContext g, GameSnapshot s) {
        List<String> hud = HudText.header(s);
        g.setTextAlign(TextAlignment.LEFT);
        g.setFont(HUD_FONT);
        double y = PAD + HUD_LINE / 2;
        for (int i = 0; i < hud.size(); i++) {
            g.setFill(color(i == 0 && HudText.timeIsLow(s) ? Palette.DANGER : Palette.HUD_TEXT));
            g.fillText(hud.get(i), PAD, y);
            y += HUD_LINE;
        }

        double top = HUD_HEIGHT;
        for (int row = 0; row < s.height(); row++) {
            for (int col = 0; col < s.width(); col++) {
                drawCell(g, PAD + col * TILE, top + row * TILE, s.cell(col, row));
            }
        }

        double messageY = top + s.height() * TILE + PAD + HUD_LINE / 2;
        g.setTextAlign(TextAlignment.LEFT);
        g.setFont(HUD_FONT);
        g.setFill(color(s.messageIsError() ? Palette.DANGER : Palette.HUD_MUTED));
        g.fillText(s.message().isEmpty() ? HudText.hint(s) : s.message(), PAD, messageY);

        if (s.screen() == Screen.MAP_EDITOR) {
            drawCursor(g, PAD + s.selectedOption() % s.width() * TILE, top + s.selectedOption() / s.width() * TILE);
        } else if (s.screen() != Screen.GAME) {
            drawOverlay(g, s, top);
        }
    }

    private void drawCell(GraphicsContext g, double x, double y, SpriteId sprite) {
        Palette.Style style = Palette.style(sprite);
        g.setFill(color(Palette.FLOOR));
        g.fillRect(x, y, TILE, TILE);
        g.setFill(color(Palette.BACKGROUND));
        g.fillRect(x + 1, y + 1, TILE - 2, TILE - 2);

        Color fg = color(style.foreground());
        Color bg = color(style.background());
        String glyph = String.valueOf(style.glyph());
        if (sprite.layer() == 0) {
            // Tiles: square blocks in their token color, the glyph cut out in the background color.
            if (sprite != SpriteId.FLOOR) {
                g.setFill(fg);
                g.fillRect(x + 3, y + 3, TILE - 6, TILE - 6);
                glyph(g, glyph, x, y, color(Palette.BACKGROUND));
            }
            return;
        }
        if (!bg.equals(color(Palette.BACKGROUND))) {
            // Inverted cell, for example the vulnerable boss.
            g.setFill(bg);
            g.fillRect(x + 3, y + 3, TILE - 6, TILE - 6);
            glyph(g, glyph, x, y, fg);
            return;
        }
        // Entities and effects: a rounded shape (DESIGN.md: bombs and power-ups may be round).
        g.setFill(fg.deriveColor(0, 1, 1, 0.22));
        g.fillRoundRect(x + 5, y + 5, TILE - 10, TILE - 10, 14, 14);
        g.setStroke(fg);
        g.setLineWidth(2);
        g.strokeRoundRect(x + 5, y + 5, TILE - 10, TILE - 10, 14, 14);
        glyph(g, glyph, x, y, fg);
    }

    /** DESIGN.md editor-cursor: a frame around the highlighted tile. */
    private void drawCursor(GraphicsContext g, double x, double y) {
        g.setStroke(color(Palette.HUD_TEXT));
        g.setLineWidth(3);
        g.strokeRect(x + 1.5, y + 1.5, TILE - 3, TILE - 3);
    }

    private void glyph(GraphicsContext g, String glyph, double x, double y, Color color) {
        g.setFont(TILE_FONT);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(color);
        g.fillText(glyph, x + TILE / 2, y + TILE / 2);
    }

    private void drawOverlay(GraphicsContext g, GameSnapshot s, double top) {
        double w = 380;
        double h = 90 + s.lines().size() * HUD_LINE + s.menuOptions().size() * 40;
        double x = (WIDTH - w) / 2;
        double y = top + (MAP_ROWS * TILE - h) / 2;
        g.setFill(color(Palette.BACKGROUND).deriveColor(0, 1, 1, 0.94));
        g.fillRoundRect(x, y, w, h, 8, 8);
        g.setStroke(color(Palette.HUD_MUTED));
        g.setLineWidth(2);
        g.strokeRoundRect(x, y, w, h, 8, 8);

        g.setTextAlign(TextAlignment.CENTER);
        g.setFont(SUBTITLE_FONT);
        g.setFill(color(s.state() == GameState.LOSE ? Palette.DANGER : Palette.ICE));
        g.fillText(s.menuTitle(), WIDTH / 2, y + 32);
        g.setFont(HUD_FONT);
        g.setFill(color(Palette.HUD_TEXT));
        double ty = y + 66;
        for (String line : s.lines()) {
            g.fillText(line, WIDTH / 2, ty);
            ty += HUD_LINE;
        }
        drawOptions(g, s, ty + 14);
    }

    private void drawOptions(GraphicsContext g, GameSnapshot s, double y) {
        g.setFont(HUD_FONT);
        g.setTextAlign(TextAlignment.CENTER);
        for (int i = 0; i < s.menuOptions().size(); i++) {
            String label = (i + 1) + ". " + s.menuOptions().get(i);
            double rowY = y + i * 40;
            if (i == s.selectedOption()) {
                g.setFill(color(Palette.HUD_TEXT));
                g.fillRoundRect(WIDTH / 2 - 120, rowY - 16, 240, 32, 4, 4);
                g.setFill(color(Palette.BACKGROUND));
            } else {
                g.setFill(color(Palette.HUD_MUTED));
            }
            g.fillText(label, WIDTH / 2, rowY);
        }
    }

    private void drawMessage(GraphicsContext g, GameSnapshot s, double y) {
        if (!s.message().isEmpty()) {
            g.setTextAlign(TextAlignment.CENTER);
            g.setFont(HUD_FONT);
            g.setFill(color(s.messageIsError() ? Palette.DANGER : Palette.HUD_MUTED));
            g.fillText(s.message(), WIDTH / 2, y);
        }
    }

    private static Color color(String hex) {
        return Color.web(hex);
    }
}
