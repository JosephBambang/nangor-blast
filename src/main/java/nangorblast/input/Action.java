package nangorblast.input;

/** In-game actions a key can be bound to. Keys come from {@code config/game.properties}. */
public enum Action {
    MOVE_UP("Move up"),
    MOVE_DOWN("Move down"),
    MOVE_LEFT("Move left"),
    MOVE_RIGHT("Move right"),
    PLACE_BOMB("Place bomb"),
    SELECT_NORMAL("Select Normal Bomb"),
    SELECT_PUMPED("Select Pumped Bomb"),
    SELECT_REMOTE("Select Remote Bomb"),
    DETONATE("Detonate Remote Bombs"),
    PAUSE("Pause");

    private final String label;

    Action(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** The property name suffix, for example {@code move_up}. */
    public String configName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
