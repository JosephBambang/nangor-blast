package nangorblast.input;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

import nangorblast.core.BombType;
import nangorblast.core.Command;
import nangorblast.core.Direction;
import nangorblast.core.InputEvent;
import nangorblast.core.InvalidConfigException;

/**
 * Maps key presses to in-game actions for each player. Loaded from properties of the form
 * {@code keys.p1.move_up=w} or {@code keys.p2.move_up=UP}; one key per action, several keys
 * separated by commas. Letters are case-insensitive.
 */
public final class KeyBindings {

    /** One key's meaning: which player and which action. */
    public record Binding(int playerId, Action action) {
    }

    public static final int MAX_PLAYERS = 2;

    private final Map<InputEvent, Binding> byKey;
    private final Map<Integer, Map<Action, List<InputEvent>>> byPlayer;

    private KeyBindings(Map<InputEvent, Binding> byKey, Map<Integer, Map<Action, List<InputEvent>>> byPlayer) {
        this.byKey = byKey;
        this.byPlayer = byPlayer;
    }

    /**
     * Reads every {@code keys.p<N>.<action>} property. Player 1 must bind every action;
     * player 2 is optional (B04).
     *
     * @throws InvalidConfigException for an unknown key name, a key bound twice, or a missing
     *                                player 1 action
     */
    public static KeyBindings fromProperties(Properties props) throws InvalidConfigException {
        Map<InputEvent, Binding> byKey = new HashMap<>();
        Map<Integer, Map<Action, List<InputEvent>>> byPlayer = new HashMap<>();
        for (int player = 1; player <= MAX_PLAYERS; player++) {
            Map<Action, List<InputEvent>> actions = new EnumMap<>(Action.class);
            for (Action action : Action.values()) {
                String name = "keys.p" + player + "." + action.configName();
                String value = props.getProperty(name);
                if (value == null || value.isBlank()) {
                    if (player == 1) {
                        throw new InvalidConfigException("Missing key binding " + name);
                    }
                    continue;
                }
                List<InputEvent> keys = new ArrayList<>();
                for (String token : value.split(",")) {
                    InputEvent key = parseKey(token.trim(), name);
                    Binding previous = byKey.put(key, new Binding(player, action));
                    if (previous != null) {
                        throw new InvalidConfigException("Key " + key.describe() + " in " + name
                                + " is already bound to player " + previous.playerId() + " "
                                + previous.action().configName());
                    }
                    keys.add(key);
                }
                actions.put(action, List.copyOf(keys));
            }
            byPlayer.put(player, actions);
        }
        return new KeyBindings(Map.copyOf(byKey), byPlayer);
    }

    /** Parses a single character ({@code w}) or a named key ({@code UP}, {@code ESCAPE}, {@code SPACE}). */
    static InputEvent parseKey(String token, String propertyName) throws InvalidConfigException {
        if (token.length() == 1) {
            return normalize(InputEvent.of(token.charAt(0)));
        }
        String upper = token.toUpperCase(Locale.ROOT);
        if (upper.equals("SPACE")) {
            return InputEvent.of(' ');
        }
        try {
            InputEvent.Key key = InputEvent.Key.valueOf(upper);
            if (key == InputEvent.Key.CHARACTER || key == InputEvent.Key.CLOSE || key == InputEvent.Key.OTHER) {
                throw new IllegalArgumentException(token);
            }
            return InputEvent.of(key);
        } catch (IllegalArgumentException e) {
            throw new InvalidConfigException("Unknown key '" + token + "' in " + propertyName, e);
        }
    }

    /** Lower-cases letters so that W and w are the same key. */
    public static InputEvent normalize(InputEvent event) {
        if (event.key() == InputEvent.Key.CHARACTER) {
            return InputEvent.of(Character.toLowerCase(event.character()));
        }
        return event;
    }

    public Optional<Binding> lookup(InputEvent event) {
        return Optional.ofNullable(byKey.get(normalize(event)));
    }

    /** Whether {@code event} is some player's pause key. */
    public boolean isPause(InputEvent event) {
        return lookup(event).map(b -> b.action() == Action.PAUSE).orElse(false);
    }

    /**
     * The command for {@code event}, addressed to {@code playerId}; empty for unbound keys and
     * for actions that are not player commands (pause).
     */
    public Optional<Command> toCommand(InputEvent event, int playerId) {
        return lookup(event).flatMap(b -> commandFor(b.action(), playerId));
    }

    static Optional<Command> commandFor(Action action, int playerId) {
        Command command = switch (action) {
            case MOVE_UP -> new Commands.Move(playerId, Direction.UP);
            case MOVE_DOWN -> new Commands.Move(playerId, Direction.DOWN);
            case MOVE_LEFT -> new Commands.Move(playerId, Direction.LEFT);
            case MOVE_RIGHT -> new Commands.Move(playerId, Direction.RIGHT);
            case PLACE_BOMB -> new Commands.PlaceBomb(playerId);
            case SELECT_NORMAL -> new Commands.SelectBomb(playerId, BombType.NORMAL);
            case SELECT_PUMPED -> new Commands.SelectBomb(playerId, BombType.PUMPED);
            case SELECT_REMOTE -> new Commands.SelectBomb(playerId, BombType.REMOTE);
            case DETONATE -> new Commands.Detonate(playerId);
            case PAUSE -> null;
        };
        return Optional.ofNullable(command);
    }

    /** The keys bound to {@code action} for {@code playerId}, for the How to Play page. */
    public List<InputEvent> keysFor(int playerId, Action action) {
        return byPlayer.getOrDefault(playerId, Map.of()).getOrDefault(action, Collections.emptyList());
    }

    public boolean hasPlayer(int playerId) {
        return !byPlayer.getOrDefault(playerId, Map.of()).isEmpty();
    }

    /** A key's name for display: {@code W}, {@code UP}, {@code SPACE}. */
    public static String displayName(InputEvent key) {
        if (key.key() == InputEvent.Key.CHARACTER) {
            return key.character() == ' ' ? "SPACE" : String.valueOf(Character.toUpperCase(key.character()));
        }
        return key.key().name();
    }
}
