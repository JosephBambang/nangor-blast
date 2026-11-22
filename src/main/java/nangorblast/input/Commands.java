package nangorblast.input;

import nangorblast.core.BombType;
import nangorblast.core.Command;
import nangorblast.core.Direction;
import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;

/** The concrete player commands (Command pattern). Each forwards to the player's own rules. */
public final class Commands {

    private Commands() {
    }

    /** F01.2.3: move one step. */
    public record Move(int playerId, Direction direction) implements Command {
        @Override
        public void execute(PlayerAgent player, GameWorld world) {
            player.requestMove(direction, world);
        }
    }

    /** F02.3.1: place the selected bomb. */
    public record PlaceBomb(int playerId) implements Command {
        @Override
        public void execute(PlayerAgent player, GameWorld world) {
            player.placeBomb(world);
        }
    }

    /** F02.3 and F02.3.2: choose the bomb type for the next placement. */
    public record SelectBomb(int playerId, BombType type) implements Command {
        @Override
        public void execute(PlayerAgent player, GameWorld world) {
            player.selectBomb(type);
        }
    }

    /** F02.3.3: detonate all of the player's Remote Bombs. */
    public record Detonate(int playerId) implements Command {
        @Override
        public void execute(PlayerAgent player, GameWorld world) {
            player.detonateRemote(world);
        }
    }
}
