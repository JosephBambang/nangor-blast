package nangorblast.world;

import java.util.Optional;
import java.util.function.Consumer;

import nangorblast.core.PowerUpReceiver;
import nangorblast.core.SpriteId;

/** The five power-ups (F06.2): map symbol (F07.2), sprite, and effect. The receiver enforces the caps. */
public enum PowerUpType {
    BOMB_UP('+', SpriteId.POWERUP_BOMB, PowerUpReceiver::increaseBombCapacity),
    FIRE_UP('f', SpriteId.POWERUP_FIRE, PowerUpReceiver::increaseBlastRange),
    SPEED_UP('s', SpriteId.POWERUP_SPEED, PowerUpReceiver::increaseSpeed),
    REMOTE_DETONATOR('r', SpriteId.POWERUP_REMOTE, PowerUpReceiver::unlockRemote),
    HEART('h', SpriteId.POWERUP_HEART, PowerUpReceiver::addLife);

    private final char symbol;
    private final SpriteId sprite;
    private final Consumer<PowerUpReceiver> effect;

    PowerUpType(char symbol, SpriteId sprite, Consumer<PowerUpReceiver> effect) {
        this.symbol = symbol;
        this.sprite = sprite;
        this.effect = effect;
    }

    public void apply(PowerUpReceiver receiver) {
        effect.accept(receiver);
    }

    public char symbol() {
        return symbol;
    }

    public SpriteId sprite() {
        return sprite;
    }

    /** The power-up with this map symbol, if there is one. */
    public static Optional<PowerUpType> fromSymbol(char symbol) {
        for (PowerUpType type : values()) {
            if (type.symbol == symbol) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
