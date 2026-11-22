package nangorblast.core;

/** The three bomb types (F02.2). The HUD shows the selected one (F02.3 #3). */
public enum BombType {
    NORMAL("NOR"),
    PUMPED("PUM"),
    REMOTE("REM");

    private final String label;

    BombType(String label) {
        this.label = label;
    }

    /** Three-letter label for the HUD. */
    public String label() {
        return label;
    }
}
