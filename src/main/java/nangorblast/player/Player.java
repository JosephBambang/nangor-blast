package nangorblast.player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import nangorblast.bomb.Bomb;
import nangorblast.bomb.BombFactory;
import nangorblast.core.BombType;
import nangorblast.core.DamageSource;
import nangorblast.core.Difficulty;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.MoveEffect;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;
import nangorblast.core.event.Events;

/**
 * Deeper, the character a person controls (F01). It moves tile by tile at its speed, slides on
 * ice, places bombs, and loses a life and respawns when hit. Power-up effects are fields here,
 * so they survive a lost life and disappear with the object on restart (F06.3 #5, #6).
 */
public class Player extends Entity implements PlayerAgent {

    /** Tiles per second. Placeholder until the team settles base speeds (PRD pending #7). */
    public static final double BASE_SPEED = 4.0;
    /** Speed Up adds 50% of the base speed, up to 100% more (F06.2). */
    private static final double SPEED_STEP = BASE_SPEED * 0.5;
    private static final double MAX_SPEED = BASE_SPEED * 2;
    /** Tolerance for timers, so that fifteen ticks of 0.1 s count as 1.5 s. */
    private static final double EPSILON = 1e-9;

    private final int playerId;
    private final Position spawn;
    private final BombFactory bombFactory;
    private final Difficulty difficulty;

    private Direction direction = Direction.DOWN;
    private int lives = Rules.START_LIVES;
    private int bombCapacity = Rules.START_BOMB_CAPACITY;
    private int blastRange = Rules.START_BLAST_RANGE;
    private double speed = BASE_SPEED;
    private boolean remoteUnlocked;
    private BombType selectedBomb = BombType.NORMAL; // F02.3 #1

    private double invulnerableTimer;
    private double moveCooldown;
    private boolean sliding;
    /** Placed bombs whose explosion is not over yet; each one uses capacity (F01.2.5 #3). */
    private final List<Bomb> bombs = new ArrayList<>();
    /** Activations that already cost a life (F01.2.2 #2). */
    private final Set<Long> damagedBy = new HashSet<>();

    public Player(int playerId, Position spawn, BombFactory bombFactory) {
        this(playerId, spawn, bombFactory, Difficulty.DEFAULT);
    }

    /** A player for a mode of the BXX bonus. */
    public Player(int playerId, Position spawn, BombFactory bombFactory, Difficulty difficulty) {
        super(spawn);
        this.difficulty = Objects.requireNonNull(difficulty, "difficulty");
        this.playerId = playerId;
        this.spawn = spawn;
        this.bombFactory = Objects.requireNonNull(bombFactory, "bombFactory");
    }

    @Override
    public void update(double dt, GameWorld world) {
        invulnerableTimer = Math.max(0, invulnerableTimer - dt);
        moveCooldown = Math.max(0, moveCooldown - dt);
        bombs.removeIf(Bomb::isFinished);
        if (sliding && canStep()) {
            slide(world);
        }
    }

    // ---- movement (F01.2.1, F01.2.3, F07.3.4) ----------------------------------------------

    /** One step, if the player is not between steps and not sliding (F07.3.4 #2). */
    @Override
    public void requestMove(Direction dir, GameWorld world) {
        if (sliding || !canStep()) {
            return;
        }
        direction = dir;
        Position target = position.translate(dir);
        if (world.isBlocked(target, this)) {
            Bomb.at(target, world).ifPresent(bomb -> bomb.kick(dir)); // B02
            return;
        }
        enter(target, world);
    }

    /** The next tile of a slide; the player stops before an obstacle (F07.3.4 #3, #4). */
    private void slide(GameWorld world) {
        Position next = position.translate(direction);
        if (world.isBlocked(next, this)) {
            sliding = false;
        } else {
            enter(next, world);
        }
    }

    /** Moves onto {@code target}; the tile decides whether the player keeps sliding (F07.3.4 #2). */
    private void enter(Position target, GameWorld world) {
        position = target;
        moveCooldown = 1.0 / speed;
        sliding = world.tileAt(target).onEnter(this) == MoveEffect.SLIDE;
    }

    private boolean canStep() {
        return moveCooldown <= EPSILON;
    }

    public boolean isSliding() {
        return sliding;
    }

    // ---- bombs (F01.2.5, F02.3) ------------------------------------------------------------

    /** Needs free capacity and a walkable tile without an active bomb (F02.3 #5, F02.3.1). */
    @Override
    public void placeBomb(GameWorld world) {
        if (activeBombs() >= bombCapacity || !world.isWalkable(position) || Bomb.at(position, world).isPresent()) {
            return;
        }
        Bomb bomb = bombFactory.create(selectedBomb, this, position);
        bombs.add(bomb);
        world.spawn(bomb);
        world.events().publish(new Events.BombPlaced(position, playerId));
    }

    /** Affects the next placement only (F02.3 #2, #4); Remote needs the detonator (F02.2.3 #1). */
    @Override
    public void selectBomb(BombType type) {
        if (type != BombType.REMOTE || remoteUnlocked) {
            selectedBomb = type;
        }
    }

    /** Explodes every active Remote Bomb of this player at the same time (F02.2.3 #3). */
    @Override
    public void detonateRemote(GameWorld world) {
        Bomb.detonateAll(bombs.stream().filter(Bomb::answersDetonator).toList(), world);
    }

    @Override
    public int activeBombs() {
        return (int) bombs.stream().filter(b -> !b.isFinished()).count();
    }

    // ---- lives (F01.2.2, F01.2.4) ----------------------------------------------------------

    @Override
    public void onHit(DamageSource source, GameWorld world) {
        if (difficulty.invulnerable()) {
            return; // Creative mode (BXX): no damage of any kind
        }
        if (!isActive() || isInvulnerable() || !damagedBy.add(source.activationId())) {
            return;
        }
        lives--;
        world.events().publish(new Events.PlayerDamaged(playerId, lives, source.kind()));
        if (isOutOfLives()) {
            deactivate(); // F01.2.2 #5
            return;
        }
        respawn(world);
    }

    /** Back on the spawn point, or on the nearest free tile if it is taken (F01.2.4). */
    private void respawn(GameWorld world) {
        position = world.nearestFreeTile(spawn, this).orElse(spawn);
        invulnerableTimer = Rules.RESPAWN_INVULNERABILITY_SECONDS;
        moveCooldown = 0;
        sliding = false;
        world.events().publish(new Events.PlayerRespawned(playerId, position));
    }

    @Override
    public boolean isInvulnerable() {
        return invulnerableTimer > EPSILON;
    }

    // ---- power-ups (F06.2) -----------------------------------------------------------------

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
        speed = Math.min(MAX_SPEED, speed + SPEED_STEP);
    }

    @Override
    public void unlockRemote() {
        remoteUnlocked = true;
    }

    @Override
    public void addLife() {
        lives = Math.min(Rules.MAX_LIVES, lives + 1);
    }

    // ---- Entity and PlayerAgent attributes (F01.1) -----------------------------------------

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
    public Optional<PlayerAgent> asPlayer() {
        return Optional.of(this);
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
    public int bombCapacity() {
        return bombCapacity;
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
        return selectedBomb;
    }
}
