package nangorblast.engine;

import java.util.List;

import nangorblast.core.InputEvent;

/**
 * A numbered menu. Keys 1..n choose an option directly; Up/Down (or W/S) move the highlight
 * and Enter chooses it. Any other key shows an error and keeps the menu open (F09.1.2 #6).
 */
abstract class MenuState implements SessionState {

    private final List<String> options;
    private int selected;

    MenuState(List<String> options) {
        this(options, 0);
    }

    /** A menu with option {@code selected} (0-based) highlighted when it opens. */
    MenuState(List<String> options, int selected) {
        this.options = List.copyOf(options);
        this.selected = selected;
    }

    @Override
    public List<String> menuOptions() {
        return options;
    }

    @Override
    public int selectedOption() {
        return selected;
    }

    /** Runs option {@code index} (0-based). */
    abstract void choose(GameSession session, int index);

    /** Lets a subclass claim extra keys first, such as P to resume from pause. */
    boolean handleExtra(GameSession session, InputEvent event) {
        return false;
    }

    @Override
    public void handle(GameSession session, InputEvent event) {
        if (handleExtra(session, event)) {
            return;
        }
        switch (event.key()) {
            case UP -> move(session, -1);
            case DOWN -> move(session, 1);
            case ENTER -> select(session, selected);
            case CHARACTER -> handleCharacter(session, event.character());
            default -> rejectInput(session, event);
        }
    }

    private void handleCharacter(GameSession session, char c) {
        char lower = Character.toLowerCase(c);
        if (lower == 'w') {
            move(session, -1);
        } else if (lower == 's') {
            move(session, 1);
        } else if (c >= '1' && c < '1' + options.size()) {
            select(session, c - '1');
        } else {
            rejectInput(session, InputEvent.of(c));
        }
    }

    private void move(GameSession session, int delta) {
        selected = Math.floorMod(selected + delta, options.size());
        session.clearMessage();
    }

    private void select(GameSession session, int index) {
        selected = index;
        session.clearMessage();
        choose(session, index);
    }

    private void rejectInput(GameSession session, InputEvent event) {
        session.showError("Invalid input " + event.describe() + ". Press 1-" + options.size()
                + ", or use Up/Down and Enter.");
    }
}
