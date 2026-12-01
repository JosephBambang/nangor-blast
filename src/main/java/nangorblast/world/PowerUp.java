package nangorblast.world;

import java.util.Objects;
import java.util.Optional;

import nangorblast.core.Collectible;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.event.Events;

/**
 * An item on the map (F06). The engine calls {@link #collect} when a player stands on its tile,
 * so enemies can never take it (F06.3 #3). It ignores damage (F03.2 #3) and blocks nobody.
 */
public class PowerUp extends Entity implements Collectible {

    private final PowerUpType type;

    public PowerUp(Position position, PowerUpType type) {
        super(position);
        this.type = Objects.requireNonNull(type, "type");
    }

    /** Applies the effect and leaves the map (F06.3 #1, #2). */
    @Override
    public void collect(PlayerAgent player, GameWorld world) {
        if (!isActive()) {
            return; // another player on the same tile took it first
        }
        deactivate();
        type.apply(player);
        world.events().publish(new Events.PowerUpCollected(player.playerId(), type.name(), position));
    }

    @Override
    public void update(double dt, GameWorld world) {
        // A power-up stays until it is collected.
    }

    @Override
    public Optional<Collectible> asCollectible() {
        return Optional.of(this);
    }

    public PowerUpType type() {
        return type;
    }

    @Override
    public EntityKind kind() {
        return EntityKind.POWER_UP;
    }

    @Override
    public SpriteId sprite() {
        return type.sprite();
    }
}
