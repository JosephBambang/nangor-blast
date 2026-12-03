package nangorblast.view.gui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import nangorblast.core.BombType;
import nangorblast.core.Difficulty;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.BossHud;
import nangorblast.core.GameSnapshot.PlayerHud;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;
import nangorblast.view.HudText;
import nangorblast.view.Palette;

/**
 * The bar above the map: timer and score, one row per player with hearts and the selected bomb
 * (F02.3 #3, F08.1 #4, F09.3), and the health of Mantis. It shows what the CLI HUD shows.
 */
final class HudPainter {

    private static final double LINE = GuiRenderer.HUD_LINE;
    private static final double LEFT = GuiRenderer.PAD;
    private static final double RIGHT = GuiRenderer.WIDTH - GuiRenderer.PAD;
    private static final double BAR_LEFT = LEFT + 76;
    private static final double BAR_WIDTH = 330;
    private static final double BAR_HEIGHT = 12;
    private static final Font FONT = Font.font("Monospaced", FontWeight.BOLD, 15);
    private static final Color TEXT = Color.web(Palette.HUD_TEXT);
    private static final Color MUTED = Color.web(Palette.HUD_MUTED);
    private static final Color DANGER = Color.web(Palette.DANGER);
    private static final Color TRACK = Color.web(Palette.FLOOR);

    private final EntityPainter entities;

    HudPainter(EntityPainter entities) {
        this.entities = entities;
    }

    void paint(GraphicsContext g, GameSnapshot s) {
        g.setFont(FONT);
        double y = GuiRenderer.PAD + LINE / 2 - 4;
        timerRow(g, s, y);
        for (PlayerHud p : s.players()) {
            y += LINE;
            playerRow(g, p, s.players().size() > 1, y);
        }
        bossRow(g, s, y + LINE);
    }

    private void timerRow(GraphicsContext g, GameSnapshot s, double y) {
        boolean low = HudText.timeIsLow(s);
        label(g, "TIME", y);
        if (s.difficulty().timed()) {
            bar(g, y, s.timeLeft() / (double) Rules.START_TIMER_SECONDS, low ? DANGER : Color.web(Palette.ICE));
            text(g, String.format("%3d", s.timeLeft()), BAR_LEFT + BAR_WIDTH + 12, y, low ? DANGER : TEXT);
        } else {
            bar(g, y, 0, TRACK); // Creative (BXX): no time limit
            infinity(g, BAR_LEFT + BAR_WIDTH / 2, y);
            text(g, " --", BAR_LEFT + BAR_WIDTH + 12, y, MUTED);
        }
        g.setTextAlign(TextAlignment.RIGHT);
        g.setFill(modeColor(s.difficulty()));
        g.fillText(s.difficulty().label(), RIGHT - 118, y);
        g.setTextAlign(TextAlignment.RIGHT);
        g.setFill(TEXT);
        g.fillText("SCORE " + String.format("%04d", s.score()), RIGHT, y);
    }

    /** Creative is green, Easy cool, Medium yellow, Hard red, like the danger it means. */
    private static Color modeColor(Difficulty d) {
        return Color.web(switch (d) {
            case CREATIVE -> Palette.EXIT;
            case EASY -> Palette.ICE;
            case MEDIUM -> Palette.WARNING;
            case HARD -> Palette.DANGER;
        });
    }

    /** The sign for no limit, drawn so it does not depend on the font. */
    private static void infinity(GraphicsContext g, double x, double y) {
        g.setStroke(Color.web(Palette.EXIT));
        g.setLineWidth(2);
        g.strokeOval(x - 12, y - 5, 12, 10);
        g.strokeOval(x, y - 5, 12, 10);
    }

    private void playerRow(GraphicsContext g, PlayerHud p, boolean coop, double y) {
        label(g, coop ? "P" + p.playerId() : "LIVES", y);
        for (int i = 0; i < Rules.MAX_LIVES; i++) {
            EntityPainter.heart(g, BAR_LEFT + 8 + i * 22, y, 8, i < p.lives() ? DANGER : TRACK);
        }
        double x = BAR_LEFT + 136;
        g.save();
        g.translate(x - 12, y - 12);
        g.scale(0.5, 0.5);
        entities.paint(g, sprite(p.selectedBomb()), 0, 0, EntityPainter.Pose.still());
        g.restore();
        g.setFont(FONT);
        text(g, "BOMB " + p.selectedBomb().label(), x + 20, y, TEXT);
        text(g, "CAP " + p.bombCapacity() + "  RANGE " + p.blastRange(), x + 124, y, MUTED);
        if (p.remoteUnlocked()) {
            g.setTextAlign(TextAlignment.RIGHT);
            g.setFill(Color.web(Palette.BOMB_REMOTE));
            g.fillText("REMOTE", RIGHT, y);
        }
    }

    private static SpriteId sprite(BombType type) {
        return switch (type) {
            case NORMAL -> SpriteId.BOMB_NORMAL;
            case PUMPED -> SpriteId.BOMB_PUMPED;
            case REMOTE -> SpriteId.BOMB_REMOTE;
        };
    }

    private void bossRow(GraphicsContext g, GameSnapshot s, double y) {
        if (s.boss().isEmpty()) {
            text(g, HudText.bossLine(s), LEFT, y, Color.web(Palette.EXIT));
            return;
        }
        BossHud boss = s.boss().get();
        label(g, "MANTIS", y);
        bar(g, y, boss.health() / (double) boss.maxHealth(), Color.web(Palette.BOSS));
        g.setStroke(Color.web(Palette.BACKGROUND));
        g.setLineWidth(2);
        for (int i = 1; i < boss.maxHealth(); i++) { // one segment per health point
            double x = BAR_LEFT + BAR_WIDTH * i / boss.maxHealth();
            g.strokeLine(x, y - BAR_HEIGHT / 2, x, y + BAR_HEIGHT / 2);
        }
        text(g, boss.health() + "/" + boss.maxHealth() + "  PHASE " + boss.phase(), BAR_LEFT + BAR_WIDTH + 12, y, TEXT);
        if (boss.vulnerable()) {
            g.setTextAlign(TextAlignment.RIGHT);
            g.setFill(Color.web(Palette.WARNING));
            g.fillText("VULNERABLE!", RIGHT, y);
        }
    }

    private static void label(GraphicsContext g, String name, double y) {
        text(g, name, LEFT, y, MUTED);
    }

    private static void text(GraphicsContext g, String value, double x, double y, Color color) {
        g.setTextAlign(TextAlignment.LEFT);
        g.setFill(color);
        g.fillText(value, x, y);
    }

    private static void bar(GraphicsContext g, double y, double share, Color color) {
        g.setFill(TRACK);
        g.fillRoundRect(BAR_LEFT, y - BAR_HEIGHT / 2, BAR_WIDTH, BAR_HEIGHT, 6, 6);
        g.setFill(color);
        g.fillRoundRect(BAR_LEFT, y - BAR_HEIGHT / 2, BAR_WIDTH * Math.clamp(share, 0.0, 1.0), BAR_HEIGHT, 6, 6);
    }
}
