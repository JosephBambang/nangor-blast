package nangorblast.view.gui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;

import nangorblast.core.Direction;
import nangorblast.core.SpriteId;
import nangorblast.view.Palette;

/**
 * Draws everything that stands on a tile. Each state also changes the shape, not only the
 * color (DESIGN.md): an invulnerable player blinks, a vulnerable Mantis gets a bright disc behind it, and
 * every bomb type has its own outline (F02.3 #10). Figures stand upright on the ground in a 48 px
 * square; warnings and the glow of a blast are flat and lie on the tile.
 */
final class EntityPainter {

    private static final double T = Projection.TILE;
    private static final Color DARK = Color.web(Palette.BACKGROUND);
    private static final Color LIGHT = Color.web(Palette.PLAYER);
    private static final Color SKIN = Color.web(Palette.SKIN);
    private static final Color MUTED = Color.web(Palette.HUD_MUTED);
    private static final Color FIRE = Color.web(Palette.EXPLOSION);
    private static final Color WARNING = Color.web(Palette.WARNING);
    private static final Color POWER = Color.web(Palette.POWERUP);

    /** How one entity looks in this frame. */
    record Pose(Direction facing, boolean moving, double clock, double age, double height) {
        static Pose still() {
            return new Pose(Direction.DOWN, false, 0, 1, 0);
        }
    }

    /** Draws the flat part of a sprite on its ground tile, below every figure. */
    void paintGround(GraphicsContext g, SpriteId sprite, double x, double y, Pose pose) {
        g.save();
        g.translate(x, y);
        switch (sprite) {
            case WARNING -> warning(g, pose);
            case EXPLOSION -> scorch(g, pose);
            default -> {
                // Figures have no flat part.
            }
        }
        g.restore();
    }

    /** Draws the figure of {@code sprite} in a 48 px square with its top-left corner at ({@code x}, {@code y}). */
    void paint(GraphicsContext g, SpriteId sprite, double x, double y, Pose pose) {
        g.save();
        g.translate(x + T / 2, y + T / 2);
        shadow(g, sprite, pose);
        g.translate(0, -pose.height());
        switch (sprite) {
            case PLAYER -> player(g, Color.web(Palette.PLAYER), pose, false);
            case PLAYER_INVULNERABLE -> blinkingPlayer(g, pose, false);
            case PLAYER_TWO -> player(g, Color.web(Palette.PLAYER_TWO), pose, true);
            case PLAYER_TWO_INVULNERABLE -> blinkingPlayer(g, pose, true);
            case ENEMY -> enemy(g, pose);
            case BOSS -> mantis(g, pose, Color.web(Palette.BOSS), DARK);
            case BOSS_VULNERABLE -> vulnerableMantis(g, pose);
            case BOMB_NORMAL -> normalBomb(g, pose);
            case BOMB_PUMPED -> pumpedBomb(g, pose);
            case BOMB_REMOTE -> remoteBomb(g, pose);
            case EXPLOSION -> explosion(g, pose);
            case POWERUP_BOMB, POWERUP_FIRE, POWERUP_SPEED, POWERUP_REMOTE, POWERUP_HEART -> powerUp(g, sprite, pose);
            case WARNING, FLOOR, WALL, DESTRUCTIBLE, REINFORCED, ICE, EXIT -> {
                // Warnings lie on the ground; tiles are drawn by TilePainter.
            }
        }
        g.restore();
    }

    // ---- characters -----------------------------------------------------------------------

    /** Deeper, a polar explorer with a trapper hat, goggles, and a backpack, in the player's color. */
    private void player(GraphicsContext g, Color coat, Pose pose, boolean second) {
        double step = pose.moving() ? Math.sin(pose.clock() * 22) : 0;
        double look = pose.facing().dx() * 3;
        Color leather = Color.web(Palette.DESTRUCTIBLE);
        Color scarf = Color.web(second ? Palette.ENEMY : Palette.EXIT);
        g.translate(0, -Math.abs(step) * 2);
        g.setFill(leather.deriveColor(0, 1, 0.5, 1)); // boots
        g.fillRoundRect(-9, 13 + step * 2, 8, 6, 4, 4);
        g.fillRoundRect(1, 13 - step * 2, 8, 6, 4, 4);
        if (look != 0) {
            g.setFill(leather.darker()); // backpack seen from the side
            g.fillRoundRect(-5 - look * 4, 0, 10, 13, 5, 5);
        }
        g.setFill(coat.deriveColor(0, 1, 0.8, 1)); // parka
        g.fillRoundRect(-11, -1, 22, 17, 9, 9);
        g.setFill(coat.deriveColor(0, 1, 0.62, 1)); // sleeves
        g.fillRoundRect(-14, 1 - step, 6, 11, 5, 5);
        g.fillRoundRect(8, 1 + step, 6, 11, 5, 5);
        if (pose.facing() == Direction.UP) {
            g.setFill(leather);
            g.fillRoundRect(-8, 0, 16, 13, 5, 5);
            g.setFill(leather.darker());
            g.fillRect(-8, 5, 16, 2);
        } else {
            g.setFill(SKIN);
            g.fillRoundRect(-9 + look, -13, 18, 14, 9, 9);
            g.setFill(DARK); // goggles
            g.fillRoundRect(-10 + look, -11, 20, 8, 5, 5);
            g.setFill(Color.web(Palette.ICE));
            g.fillRoundRect(-8 + look * 1.4, -9.5, 7, 5, 3, 3);
            g.fillRoundRect(1 + look * 1.4, -9.5, 7, 5, 3, 3);
        }
        g.setFill(leather); // hat with ear flaps
        g.fillRoundRect(-12, -22, 24, 13, 12, 12);
        g.fillRoundRect(-14, -14, 6, 13, 5, 5);
        g.fillRoundRect(8, -14, 6, 13, 5, 5);
        g.setFill(coat); // fur trim
        g.fillRoundRect(-12, -16, 24, 5, 5, 5);
        g.setFill(scarf);
        g.fillRoundRect(-9, -1, 18, 5, 4, 4);
        g.fillRoundRect(second ? -8 : 3, 1, 5, 9, 3, 3);
    }

    /** F01.2.4 #2: gray and blinking while invulnerable, and inside a thin bubble. */
    private void blinkingPlayer(GraphicsContext g, Pose pose, boolean second) {
        g.setGlobalAlpha((int) (pose.clock() * 10) % 2 == 0 ? 0.9 : 0.4);
        g.save();
        player(g, MUTED, pose, second);
        g.restore();
        g.setGlobalAlpha(0.8);
        g.setStroke(LIGHT);
        g.setLineWidth(1.5);
        g.strokeOval(-20, -22, 40, 44);
    }

    /** A frost beetle; it turns to where it walks. Drawn facing down. */
    private void enemy(GraphicsContext g, Pose pose) {
        Color shell = Color.web(Palette.ENEMY);
        g.setFill(shell.deriveColor(0, 1, 0.35, 1)); // belly, gives the beetle its height
        g.fillOval(-13, -3, 26, 20);
        g.translate(0, 4);
        g.scale(1, 0.82); // seen at an angle
        double scuttle = pose.moving() ? Math.sin(pose.clock() * 26) * 2.5 : Math.sin(pose.clock() * 3) * 0.6;
        g.rotate(switch (pose.facing()) {
            case DOWN -> 0;
            case LEFT -> 90;
            case UP -> 180;
            case RIGHT -> 270;
        });
        g.setStroke(shell.deriveColor(0, 1, 0.45, 1));
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineWidth(3);
        for (int i = -1; i <= 1; i++) {
            double swing = i % 2 == 0 ? scuttle : -scuttle;
            g.strokePolyline(new double[] {-9, -15, -18}, new double[] {i * 7 - 2, i * 8 - 3 + swing, i * 8 + 2 + swing}, 3);
            g.strokePolyline(new double[] {9, 15, 18}, new double[] {i * 7 - 2, i * 8 - 3 - swing, i * 8 + 2 - swing}, 3);
        }
        g.setFill(shell.deriveColor(0, 1, 0.5, 1)); // head and horns
        g.fillOval(-7, 6, 14, 12);
        g.setLineWidth(2.5);
        g.strokeLine(-4, 15, -8, 20);
        g.strokeLine(4, 15, 8, 20);
        g.setFill(WARNING);
        g.fillOval(-5.5, 10, 4, 4.5);
        g.fillOval(1.5, 10, 4, 4.5);
        g.setFill(new RadialGradient(0, 0, -4, -6, 20, false, CycleMethod.NO_CYCLE,
                new Stop(0, shell.interpolate(LIGHT, 0.3)), new Stop(1, shell.deriveColor(0, 1, 0.72, 1))));
        g.fillOval(-12, -15, 24, 26);
        g.setStroke(shell.deriveColor(0, 1, 0.45, 1));
        g.setLineWidth(1.8);
        g.strokeLine(0, -15, 0, 11);
        g.setFill(Color.web(Palette.ICE)); // ice crystals on the shell
        for (double[] c : new double[][] {{-6, -8}, {6, -8}, {-6, 1}, {6, 1}}) {
            g.fillPolygon(new double[] {c[0], c[0] + 3, c[0], c[0] - 3}, new double[] {c[1] - 5, c[1], c[1] + 4, c[1]}, 4);
        }
    }

    /** Mantis: a triangular head, two raised scythes, and a long body. */
    private void mantis(GraphicsContext g, Pose pose, Color body, Color detail) {
        double sway = Math.sin(pose.clock() * 4) * 2;
        double side = pose.facing().dx() * 3;
        g.translate(0, 17);
        g.scale(1.2, 1.2); // taller than everyone else, still standing on the same spot
        g.translate(0, -17);
        g.setStroke(body);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineWidth(3); // legs
        g.strokeLine(-6, 8, -15, 19);
        g.strokeLine(6, 8, 15, 19);
        g.setFill(body.deriveColor(0, 1, 0.75, 1)); // abdomen
        g.fillOval(-8, -1, 16, 21);
        g.setLineWidth(4); // arms and scythes
        g.strokePolyline(new double[] {-5, -17, -15 + sway}, new double[] {2, -3, -15}, 3);
        g.strokePolyline(new double[] {5, 17, 15 - sway}, new double[] {2, -3, -15}, 3);
        g.setFill(LIGHT.interpolate(body, 0.2));
        g.fillPolygon(new double[] {-16 + sway, -22 + sway, -13 + sway}, new double[] {-15, -2, -19}, 3);
        g.fillPolygon(new double[] {16 - sway, 22 - sway, 13 - sway}, new double[] {-15, -2, -19}, 3);
        g.setFill(body); // head
        g.fillPolygon(new double[] {-11 + side, 11 + side, side}, new double[] {-17, -17, 3}, 3);
        g.setLineWidth(1.5);
        g.strokeLine(-4 + side, -17, -8 + side, -23);
        g.strokeLine(4 + side, -17, 8 + side, -23);
        g.setFill(detail);
        g.fillOval(-9 + side, -16, 6, 7);
        g.fillOval(3 + side, -16, 6, 7);
    }

    /** The damage window: a bright disc behind Mantis, and Mantis dark in front of it. */
    private void vulnerableMantis(GraphicsContext g, Pose pose) {
        Color boss = Color.web(Palette.BOSS);
        double pulse = 0.5 + 0.5 * Math.sin(pose.clock() * 10);
        g.setFill(boss.deriveColor(0, 1, 1, 0.25 + 0.2 * pulse));
        g.fillOval(-30, -34, 60, 60);
        g.setFill(boss);
        g.fillOval(-25, -29, 50, 50);
        g.translate(Math.sin(pose.clock() * 30) * 0.8, 0);
        mantis(g, pose, DARK, WARNING);
    }

    // ---- bombs ----------------------------------------------------------------------------

    private void normalBomb(GraphicsContext g, Pose pose) {
        double r = 13 + pulse(pose);
        ball(g, r, Color.web(Palette.BOMB));
        fuse(g, pose);
    }

    /** Bigger, with a warm band and studs. */
    private void pumpedBomb(GraphicsContext g, Pose pose) {
        Color pink = Color.web(Palette.BOMB_PUMPED);
        double r = 16 + pulse(pose);
        g.setFill(pink.deriveColor(0, 1, 0.8, 1));
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            g.fillOval(Math.cos(a) * r - 3.5, Math.sin(a) * r - 1.5, 7, 7);
        }
        ball(g, r, pink);
        g.setStroke(pink.interpolate(LIGHT, 0.4));
        g.setLineWidth(3);
        g.strokeArc(-r, -r + 2, 2 * r, 2 * r, 200, 140, ArcType.OPEN);
        fuse(g, pose);
    }

    /** Square, with an antenna and a blinking light instead of a fuse. */
    private void remoteBomb(GraphicsContext g, Pose pose) {
        Color blue = Color.web(Palette.BOMB_REMOTE);
        g.setFill(DARK.interpolate(blue, 0.28));
        g.fillRoundRect(-13, -9, 26, 24, 8, 8);
        g.setStroke(blue);
        g.setLineWidth(2);
        g.strokeRoundRect(-13, -9, 26, 24, 8, 8);
        g.strokeLine(6, -9, 10, -20);
        boolean on = (int) (pose.clock() * 4) % 2 == 0;
        g.setFill(on ? Color.web(Palette.DANGER) : blue);
        g.fillOval(7, -24, 7, 7);
        g.setFill(on ? blue : blue.deriveColor(0, 1, 0.6, 1));
        g.fillRoundRect(-8, -3, 16, 5, 3, 3);
        g.setFill(blue.deriveColor(0, 1, 0.7, 1));
        g.fillRect(-8, 6, 4, 4);
        g.fillRect(-2, 6, 4, 4);
        g.fillRect(4, 6, 4, 4);
    }

    private static double pulse(Pose pose) {
        return Math.sin(pose.age() * 7) * 1.5;
    }

    private static void ball(GraphicsContext g, double r, Color tint) {
        g.setFill(new RadialGradient(0, 0, -r * 0.35, -r * 0.35 + 2, r * 1.5, false, CycleMethod.NO_CYCLE,
                new Stop(0, tint), new Stop(0.35, DARK.interpolate(tint, 0.4)), new Stop(1, DARK)));
        g.fillOval(-r, -r + 2, 2 * r, 2 * r);
        g.setStroke(tint);
        g.setLineWidth(1.5);
        g.strokeOval(-r, -r + 2, 2 * r, 2 * r);
    }

    private static void fuse(GraphicsContext g, Pose pose) {
        g.setStroke(Color.web(Palette.DESTRUCTIBLE));
        g.setLineWidth(3);
        g.strokePolyline(new double[] {4, 8, 13}, new double[] {-9, -16, -17}, 3);
        double spark = 3 + 2 * Math.abs(Math.sin(pose.clock() * 18));
        g.setFill(FIRE);
        g.fillOval(13 - spark, -18 - spark, 2 * spark, 2 * spark);
        g.setFill(WARNING);
        g.fillOval(13 - spark / 2, -18 - spark / 2, spark, spark);
    }

    // ---- effects --------------------------------------------------------------------------

    /** The burning ground fills the tile exactly, so the blast area can be read. */
    private void scorch(GraphicsContext g, Pose pose) {
        double d = Projection.DEPTH;
        g.setFill(FIRE.deriveColor(0, 1, 0.55 + 0.1 * Math.sin(pose.clock() * 25), 1));
        g.fillRect(1, 1, T - 2, d - 2);
        g.setFill(new RadialGradient(0, 0, T / 2, d / 2, T * 0.6, false, CycleMethod.NO_CYCLE,
                new Stop(0, WARNING), new Stop(0.6, FIRE), new Stop(1, FIRE.deriveColor(0, 1, 1, 0))));
        g.fillRect(1, 1, T - 2, d - 2);
    }

    /** Tongues of fire that shoot up from the burning ground. */
    private void explosion(GraphicsContext g, Pose pose) {
        double grow = 0.55 + 0.45 * Math.min(1, pose.age() / 0.1);
        for (int i = -1; i <= 1; i++) {
            double sway = Math.sin(pose.clock() * 30 + i * 2) * 3;
            double tall = (i == 0 ? 42 : 31) * grow + Math.sin(pose.clock() * 37 + i) * 3;
            tongue(g, i * 14, 20, 20, tall, sway, FIRE.deriveColor(0, 1, 1, 0.92));
            tongue(g, i * 14, 20, 13, tall * 0.7, sway, WARNING);
            tongue(g, i * 14, 20, 7, tall * 0.42, sway, LIGHT);
        }
    }

    private static void tongue(GraphicsContext g, double x, double base, double width, double tall, double sway, Color c) {
        g.setFill(c);
        g.fillOval(x - width / 2, base - width, width, width);
        g.fillPolygon(new double[] {x - width / 2, x + sway, x + width / 2},
                new double[] {base - width / 2, base - tall, base - width / 2}, 3);
    }

    /** A dashed frame painted on the ground with an exclamation mark (F05.3.1 rule 4). */
    private void warning(GraphicsContext g, Pose pose) {
        double d = Projection.DEPTH;
        double pulse = 0.5 + 0.5 * Math.sin(pose.clock() * 12);
        g.setFill(WARNING.deriveColor(0, 1, 1, 0.2 + 0.3 * pulse));
        g.fillRoundRect(2, 2, T - 4, d - 4, 6, 6);
        g.setStroke(WARNING);
        g.setLineWidth(2.5);
        g.setLineDashes(8, 5);
        g.strokeRoundRect(3, 3, T - 6, d - 6, 6, 6);
        g.setLineDashes();
        g.setFill(WARNING);
        g.fillRoundRect(T / 2 - 3, 5, 6, 13, 4, 4); // high enough to show above a block in front
        g.fillOval(T / 2 - 3.5, 20, 7, 5);
    }

    // ---- power-ups ------------------------------------------------------------------------

    private void powerUp(GraphicsContext g, SpriteId sprite, Pose pose) {
        g.translate(0, Math.sin(pose.clock() * 3.5) * 3 - 5); // floats above its shadow
        g.setFill(POWER.deriveColor(0, 1, 0.3, 1));
        g.fillRoundRect(-16, -16, 32, 32, 12, 12);
        g.setStroke(POWER);
        g.setLineWidth(2.5);
        g.strokeRoundRect(-16, -16, 32, 32, 12, 12);
        switch (sprite) {
            case POWERUP_BOMB -> {
                g.scale(0.62, 0.62);
                normalBomb(g, Pose.still());
                g.scale(1 / 0.62, 1 / 0.62);
                plus(g, 8, 7);
            }
            case POWERUP_FIRE -> flame(g);
            case POWERUP_SPEED -> {
                g.setFill(WARNING);
                g.fillPolygon(new double[] {3, -8, -1, -4, 8, 1}, new double[] {-13, 2, 2, 13, -3, -3}, 6);
            }
            case POWERUP_REMOTE -> {
                g.setStroke(Color.web(Palette.BOMB_REMOTE));
                g.setLineWidth(2.5);
                g.strokeLine(0, 10, 0, -2);
                g.strokeArc(-5, -9, 10, 10, 30, 120, ArcType.OPEN);
                g.strokeArc(-10, -13, 20, 20, 30, 120, ArcType.OPEN);
                g.setFill(Color.web(Palette.DANGER));
                g.fillOval(-3.5, -4, 7, 7);
                g.setFill(Color.web(Palette.BOMB_REMOTE));
                g.fillRoundRect(-7, 7, 14, 5, 3, 3);
            }
            default -> heart(g, 0, 0, 11, Color.web(Palette.DANGER));
        }
    }

    private static void flame(GraphicsContext g) {
        g.setFill(FIRE);
        g.fillOval(-8, -3, 16, 15);
        g.fillPolygon(new double[] {-8, -4, 1, 8}, new double[] {4, -5, -14, 3}, 4);
        g.setFill(WARNING);
        g.fillOval(-4, 2, 8, 9);
        g.fillPolygon(new double[] {-4, 0, 4}, new double[] {6, -5, 6}, 3);
    }

    private static void plus(GraphicsContext g, double x, double y) {
        g.setFill(POWER);
        g.fillRect(x - 5, y - 1.5, 10, 3);
        g.fillRect(x - 1.5, y - 5, 3, 10);
    }

    /** A heart of the given half width centered on ({@code x}, {@code y}); also used by the HUD. */
    static void heart(GraphicsContext g, double x, double y, double size, Color color) {
        g.setFill(color);
        g.fillOval(x - size, y - size * 0.85, size * 1.1, size * 1.1);
        g.fillOval(x - size * 0.1, y - size * 0.85, size * 1.1, size * 1.1);
        g.fillPolygon(new double[] {x - size * 0.94, x + size * 0.94, x},
                new double[] {y - size * 0.05, y - size * 0.05, y + size}, 3);
    }

    /** A soft shadow on the ground. It stays there and gets smaller while the figure is in the air. */
    private static void shadow(GraphicsContext g, SpriteId sprite, Pose pose) {
        double half = switch (sprite) {
            case PLAYER, PLAYER_INVULNERABLE, PLAYER_TWO, PLAYER_TWO_INVULNERABLE -> 14;
            case ENEMY, BOMB_PUMPED -> 17;
            case BOSS, BOSS_VULNERABLE -> 19;
            case BOMB_NORMAL, BOMB_REMOTE -> 14;
            case POWERUP_BOMB, POWERUP_FIRE, POWERUP_SPEED, POWERUP_REMOTE, POWERUP_HEART -> 12;
            default -> 0;
        } * (1 - pose.height() / 120);
        if (half <= 0) {
            return;
        }
        g.setFill(Color.color(0, 0, 0, 0.2));
        g.fillOval(-half - 2, 16 - half * 0.42 - 1, 2 * half + 6, half * 0.84 + 2);
        g.setFill(Color.color(0, 0, 0, 0.3));
        g.fillOval(-half + 1, 16 - half * 0.36, 2 * half, half * 0.72);
    }
}
