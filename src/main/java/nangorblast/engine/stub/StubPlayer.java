package nangorblast.engine.stub;

import java.util.Optional;

import nangorblast.core.BombType;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;
import nangorblast.core.event.Events;

/**
 * Placeholder player until P-01 and P-02: walks one tile per step at its speed, loses a life
 * and respawns when hit, and keeps power-up stats. It cannot place bombs or slide on ice.
 */
public final class StubPlayer extends Entity implements PlayerAgent {

    private static final double BASE_SPEED = 4.0; // tiles per second

    private final int playerId;
    private final Position spawn;
    private Direction direction = Direction.DOWN;
    private int lives = Rules.START_LIVES;
    private int bombCapacity = Rules.START_BOMB_CAPACITY;
    private int blastRange = Rules.START_BLAST_RANGE;
    private double speed = BASE_SPEED;
    private boolean remoteUnlocked;
    private BombType selected = BombType.NORMAL;
    private double invulnerableFor;
    private double moveCooldown;

    public StubPlayer(int playerId, Position spawn) {
        super(spawn);
        this.playerId = playerId;
        this.spawn = spawn;
    }

    @Override
    public EntityKind kind() {
        return EntityKind.PLAYER;
    }

    @Override
    public SpriteId sprite() {
        if (playerId == 2) {
            return isInvulnerable() ? SpriteId.PLAYER_TWO_INVULNERABLE : SpriteId.PLAYER_TWO;
        }
        return isInvulnerable() ? SpriteId.PLAYER_INVULNERABLE : SpriteId.PLAYER;
    }

    @Override
    public void update(double dt, GameWorld world) {
        invulnerableFor = Math.max(0, invulnerableFor - dt);
        moveCooldown = Math.max(0, moveCooldown - dt);
    }

    @Override
    public Optional<PlayerAgent> asPlayer() {
        return Optional.of(this);
    }

    @Override
    public void onHit(DamageSource source, GameWorld world) {
        if (isInvulnerable() || isOutOfLives()) {
            return;
        }
        lives--;
        world.events().publish(new Events.PlayerDamaged(playerId, lives, source.kind()));
        if (isOutOfLives()) {
            deactivate();
            return;
        }
        position = world.nearestFreeTile(spawn, this).orElse(spawn);
        invulnerableFor = Rules.RESPAWN_INVULNERABILITY_SECONDS;
        world.events().publish(new Events.PlayerRespawned(playerId, position));
    }

    @Override
    public void requestMove(Direction dir, GameWorld world) {
        direction = dir;
        if (moveCooldown > 0) {
            return;
        }
        Position target = position.translate(dir);
        if (!world.isBlocked(target, this)) {
            position = target;
            moveCooldown = 1.0 / speed;
        }
    }

    @Override
    public void placeBomb(GameWorld world) {
        // Bombs arrive with A-01.
    }

    @Override
    public void selectBomb(BombType type) {
        if (type != BombType.REMOTE || remoteUnlocked) {
            selected = type;
        }
    }

    @Override
    public void detonateRemote(GameWorld world) {
        // Remote Bombs arrive with A-03.
    }

    @Override
    public int playerId() {
        return playerId;
    }

    @Override
    public Direction direction() {
        return direction;
    }

    @Override
    public int lives() {
        return lives;
    }

    @Override
    public boolean isInvulnerable() {
        return invulnerableFor > 0;
    }

    @Override
    public int bombCapacity() {
        return bombCapacity;
    }

    @Override
    public int activeBombs() {
        return 0;
    }

    @Override
    public int blastRange() {
        return blastRange;
    }

    @Override
    public double speed() {
        return speed;
    }

    @Override
    public boolean isRemoteUnlocked() {
        return remoteUnlocked;
    }

    @Override
    public BombType selectedBomb() {
        return selected;
    }

    @Override
    public void increaseBombCapacity() {
        bombCapacity = Math.min(Rules.MAX_BOMB_CAPACITY, bombCapacity + 1);
    }

    @Override
    public void increaseBlastRange() {
        blastRange = Math.min(Rules.MAX_BLAST_RANGE, blastRange + 1);
    }

    @Override
    public void increaseSpeed() {
        speed = Math.min(BASE_SPEED * 2, speed + BASE_SPEED * 0.5);
    }

    @Override
    public void unlockRemote() {
        remoteUnlocked = true;
    }

    @Override
    public void addLife() {
        lives = Math.min(Rules.MAX_LIVES, lives + 1);
    }
}
