package nangorblast.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import nangorblast.core.BombType;
import nangorblast.core.Command;
import nangorblast.core.Direction;
import nangorblast.core.InputEvent;
import nangorblast.core.InvalidConfigException;

class KeyBindingsTest {

    @Test
    void mapsKeysToCommandsCaseInsensitively() throws InvalidConfigException {
        KeyBindings bindings = KeyBindings.fromProperties(props());
        assertEquals(Optional.of(new Commands.Move(1, Direction.UP)), bindings.toCommand(InputEvent.of('w'), 1));
        assertEquals(Optional.of(new Commands.Move(1, Direction.UP)), bindings.toCommand(InputEvent.of('W'), 1));
        assertEquals(Optional.of(new Commands.PlaceBomb(1)), bindings.toCommand(InputEvent.of(' '), 1));
        assertEquals(Optional.of(new Commands.SelectBomb(1, BombType.PUMPED)), bindings.toCommand(InputEvent.of('e'), 1));
        assertEquals(Optional.of(new Commands.Detonate(1)), bindings.toCommand(InputEvent.of('q'), 1));
    }

    @Test
    void secondPlayerKeysCarryTheirPlayerId() throws InvalidConfigException {
        Properties p = props();
        p.setProperty("keys.p2.move_up", "UP");
        KeyBindings bindings = KeyBindings.fromProperties(p);
        assertEquals(2, bindings.lookup(InputEvent.of(InputEvent.Key.UP)).orElseThrow().playerId());
        assertTrue(bindings.hasPlayer(2));
    }

    @Test
    void pauseIsNotAPlayerCommand() throws InvalidConfigException {
        KeyBindings bindings = KeyBindings.fromProperties(props());
        assertTrue(bindings.isPause(InputEvent.of('p')));
        assertTrue(bindings.isPause(InputEvent.of(InputEvent.Key.ESCAPE)));
        assertTrue(bindings.toCommand(InputEvent.of('p'), 1).isEmpty());
    }

    @Test
    void unboundKeysAreIgnored() throws InvalidConfigException {
        KeyBindings bindings = KeyBindings.fromProperties(props());
        Optional<Command> none = bindings.toCommand(InputEvent.of('z'), 1);
        assertTrue(none.isEmpty());
        assertFalse(bindings.hasPlayer(2));
    }

    @Test
    void rejectsDuplicatesUnknownNamesAndMissingActions() {
        Properties dup = props();
        dup.setProperty("keys.p1.detonate", "w");
        assertThrows(InvalidConfigException.class, () -> KeyBindings.fromProperties(dup));

        Properties unknown = props();
        unknown.setProperty("keys.p1.detonate", "F13");
        assertThrows(InvalidConfigException.class, () -> KeyBindings.fromProperties(unknown));

        Properties missing = props();
        missing.remove("keys.p1.pause");
        assertThrows(InvalidConfigException.class, () -> KeyBindings.fromProperties(missing));
    }

    @Test
    void displayNames() {
        assertEquals("W", KeyBindings.displayName(InputEvent.of('w')));
        assertEquals("SPACE", KeyBindings.displayName(InputEvent.of(' ')));
        assertEquals("UP", KeyBindings.displayName(InputEvent.of(InputEvent.Key.UP)));
    }

    private static Properties props() {
        Properties props = new Properties();
        props.setProperty("keys.p1.move_up", "w");
        props.setProperty("keys.p1.move_down", "s");
        props.setProperty("keys.p1.move_left", "a");
        props.setProperty("keys.p1.move_right", "d");
        props.setProperty("keys.p1.place_bomb", "b, SPACE");
        props.setProperty("keys.p1.select_normal", "n");
        props.setProperty("keys.p1.select_pumped", "e");
        props.setProperty("keys.p1.select_remote", "r");
        props.setProperty("keys.p1.detonate", "q");
        props.setProperty("keys.p1.pause", "p,ESCAPE");
        return props;
    }
}
