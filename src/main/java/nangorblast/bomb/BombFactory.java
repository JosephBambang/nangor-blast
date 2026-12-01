package nangorblast.bomb;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiFunction;

import nangorblast.core.BombType;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;

/** Creates the bomb for a selected {@link BombType} (Factory pattern); a new type is one new entry. */
public final class BombFactory {

    private final Map<BombType, BiFunction<PlayerAgent, Position, Bomb>> makers = new EnumMap<>(BombType.class);

    public BombFactory() {
        makers.put(BombType.NORMAL, NormalBomb::new);
        makers.put(BombType.PUMPED, PumpedBomb::new);
        makers.put(BombType.REMOTE, RemoteBomb::new);
    }

    public Bomb create(BombType type, PlayerAgent owner, Position position) {
        return makers.get(type).apply(owner, position);
    }
}
