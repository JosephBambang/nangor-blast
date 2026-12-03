package nangorblast.view;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.BossHud;
import nangorblast.core.GameSnapshot.PlayerHud;

/** HUD lines shared by both views, so the CLI and GUI show the same information. */
public final class HudText {

    private HudText() {
    }

    /** Lives, score, timer, and the mode (F08.1 #4, F09.3, BXX); Creative has no timer. */
    public static String statusLine(GameSnapshot s) {
        StringBuilder line = new StringBuilder();
        List<PlayerHud> players = s.players();
        if (players.size() == 1) {
            PlayerHud p = players.get(0);
            line.append("LIVES ").append(p.lives());
        } else {
            for (PlayerHud p : players) {
                line.append('P').append(p.playerId()).append(" LIVES ").append(p.lives()).append("  ");
            }
        }
        line.append("   SCORE ").append(String.format("%04d", s.score()));
        line.append("   TIME ").append(s.difficulty().timed() ? String.format("%3d", s.timeLeft()) : " --");
        line.append("   ").append(s.difficulty().label());
        return line.toString().trim();
    }

    /** Selected bomb and current stats, one line per player. */
    public static List<String> bombLines(GameSnapshot s) {
        List<String> lines = new ArrayList<>();
        for (PlayerHud p : s.players()) {
            String prefix = s.players().size() > 1 ? "P" + p.playerId() + " " : "";
            lines.add(prefix + "BOMB " + p.selectedBomb().label() + "  CAP " + p.bombCapacity()
                    + "  RANGE " + p.blastRange() + (p.remoteUnlocked() ? "  REMOTE" : ""));
        }
        return lines;
    }

    /** Boss health and phase; "VULNERABLE" while it can be damaged. Empty if no boss is alive. */
    public static String bossLine(GameSnapshot s) {
        if (s.boss().isEmpty()) {
            return "MANTIS DEFEATED";
        }
        BossHud b = s.boss().get();
        return "MANTIS HP " + b.health() + "/" + b.maxHealth() + "  PHASE " + b.phase()
                + (b.vulnerable() ? "  VULNERABLE!" : "");
    }

    /** The lines above the map: HUD during play, brush and keys in the Map Maker. */
    public static List<String> header(GameSnapshot s) {
        if (s.screen() == GameSnapshot.Screen.MAP_EDITOR) {
            return s.lines();
        }
        List<String> header = new ArrayList<>();
        header.add(statusLine(s));
        header.addAll(bombLines(s));
        header.add(bossLine(s));
        return header;
    }

    /** Key hint for the message line under the map when no message is shown. */
    public static String hint(GameSnapshot s) {
        return switch (s.screen()) {
            case PAUSE, GAME_OVER -> "Press 1-" + s.menuOptions().size() + ", or use Up/Down and Enter";
            case MAP_EDITOR -> "Esc to return to the menu";
            default -> "P or Esc to pause";
        };
    }

    public static boolean timeIsLow(GameSnapshot s) {
        return s.screen() != GameSnapshot.Screen.MAP_EDITOR && s.difficulty().timed() && s.timeLeft() < Palette.LOW_TIME_SECONDS;
    }
}
