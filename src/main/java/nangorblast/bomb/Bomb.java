package nangorblast.bomb;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import nangorblast.core.BombType;
import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.event.Events;

/**
 * Base class of the three bombs (F02). The type, range, and owner are fixed when the bomb is
 * placed (F02.3 #4). Subclasses decide the fuse, the range, and the damage rules.
 */
public abstract class Bomb extends Entity {

    /** Tiles per second of a kicked bomb (B02). */
    public static final double KICK_SPEED = 8.0;
    private static final double SECONDS_PER_STEP = 1.0 / KICK_SPEED;
    /** Tolerance for timers, so that ninety ticks of 1/30 s count as 3 s. */
    private static final double EPSILON = 1e-9;

    protected final BombType type;
    protected final PlayerAgent owner;
    protected double fuseTime;
    protected final int blastRange;

    private Explosion explosion;
    private Direction rolling;
    private double rollTimer;

    protected Bomb(BombType type, PlayerAgent owner, Position position, double fuseTime, int blastRange) {
        super(position);
        this.type = Objects.requireNonNull(type, "type");
        this.owner = Objects.requireNonNull(owner, "owner");
        this.fuseTime = fuseTime;
        this.blastRange = blastRange;
    }

    /** Damage to a vulnerable boss (F05.3.1, Aturan Umum Boss 5). */
    protected abstract int bossDamage();

    /** Whether the blast destroys a Reinforced Block (F04.2.3 #1). */
    protected abstract boolean breaksReinforced();

    /** Whether the DETONATE command triggers this bomb (F02.2.3 #3). */
    public boolean answersDetonator() {
        return false;
    }

    // ---- fuse and explosion ---------------------------------------------------------------

    /** The fuse runs on game time (F02.3 #9) and keeps running while the bomb rolls (B02). */
    @Override
    public void update(double dt, GameWorld world) {
        roll(dt, world);
        fuseTime -= dt;
        if (fuseTime <= EPSILON) {
            detonate(world);
        }
    }

    /** Another bomb's explosion triggers this one at once (F02.3 #7). */
    @Override
    public void onHit(DamageSource source, GameWorld world) {
        if (source.kind() == DamageKind.EXPLOSION) {
            detonate(world);
        }
    }

    /** Explodes now, together with every bomb the blast reaches. */
    public final void detonate(GameWorld world) {
        detonateAll(List.of(this), world);
    }

    /**
     * Explodes {@code bombs} and everything they set off in one step. A work queue replaces
     * recursion, and an exploded bomb is inactive and skipped, so each bomb explodes once
     * (F02.3 #8) and the chain ends after at most one round per bomb (F03.2 #6).
     */
    public static void detonateAll(Collection<? extends Bomb> bombs, GameWorld world) {
        Deque<Bomb> pending = new ArrayDeque<>(bombs);
        List<Explosion> blasts = new ArrayList<>();
        while (!pending.isEmpty()) {
            Bomb bomb = pending.poll();
            if (!bomb.isActive()) {
                continue;
            }
            Explosion blast = bomb.explode(world);
            blasts.add(blast);
            for (Position p : blast.area()) {
                at(p, world).ifPresent(pending::add);
            }
        }
        // Measured first, applied after, so the order inside a chain does not matter.
        blasts.forEach(b -> b.destroyBlocks(world));
        blasts.forEach(b -> b.damage(world));
    }

    private Explosion explode(GameWorld world) {
        deactivate();
        DamageSource source = new DamageSource.Damage(DamageKind.EXPLOSION, world.nextActivationId(),
                bossDamage(), breaksReinforced(), owner.playerId());
        explosion = new Explosion(position, blastRange, owner, source);
        world.spawn(explosion);
        explosion.spread(world);
        world.events().publish(new Events.BombExploded(position, owner.playerId()));
        return explosion;
    }

    /** True once the explosion is over; only then the owner gets the capacity back (F01.2.5 #3). */
    public boolean isFinished() {
        return explosion != null && !explosion.isActive();
    }

    // ---- Bomb Kick (B02) ------------------------------------------------------------------

    /** Sends the bomb rolling until something stops it. A rolling bomb cannot be kicked again. */
    public void kick(Direction direction) {
        if (rolling == null) {
            rolling = direction;
            rollTimer = 0;
        }
    }

    /** The speed of a kicked bomb. */
    @Override
    public double speed() {
        return KICK_SPEED;
    }

    public boolean isRolling() {
        return rolling != null;
    }

    private void roll(double dt, GameWorld world) {
        rollTimer += dt;
        while (rolling != null && rollTimer >= SECONDS_PER_STEP - EPSILON) {
            rollTimer -= SECONDS_PER_STEP;
            Position next = position.translate(rolling);
            if (canRollTo(next, world)) {
                position = next;
            } else {
                rolling = null;
            }
        }
    }

    /** Blocks, the map edge, bombs, enemies, and players stop a rolling bomb. */
    private boolean canRollTo(Position p, GameWorld world) {
        return !world.isBlocked(p, this)
                && world.entitiesAt(p).stream().noneMatch(e -> e.asPlayer().isPresent());
    }

    // ---- queries --------------------------------------------------------------------------

    /** The active bomb on {@code p}, if any. */
    public static Optional<Bomb> at(Position p, GameWorld world) {
        return world.entitiesAt(p).stream().filter(Bomb.class::isInstance).map(Bomb.class::cast).findFirst();
    }

    /**
     * An active bomb stops everyone from entering its tile (F01.2.1 #2, F01.2.5 #2). Leaving is
     * never blocked, because only the target tile of a step is checked.
     */
    @Override
    public boolean blocks(Entity mover) {
        return true;
    }

    public BombType type() {
        return type;
    }

    public PlayerAgent owner() {
        return owner;
    }

    /** Seconds left on the fuse (F02.1). */
    public double fuseTime() {
        return fuseTime;
    }

    public int blastRange() {
        return blastRange;
    }

    @Override
    public EntityKind kind() {
        return EntityKind.BOMB;
    }
}
