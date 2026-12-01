package nangorblast.bomb;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;

/**
 * The plus-shaped blast of one bomb (F03). Its area is fixed when it starts; for the next
 * 0.5 s everything on the area is hit on every tick, and each target counts the activation
 * once (F01.2.2 #2).
 *
 * <p>It holds its {@link DamageSource} instead of implementing it, because {@code Entity.kind()}
 * and {@code DamageSource.kind()} return different types.
 */
public final class Explosion extends Entity {

    /** F03.2 #1. */
    public static final double DURATION_SECONDS = 0.5;
    /** Tolerance for the timer, so that five ticks of 0.1 s count as 0.5 s. */
    private static final double EPSILON = 1e-9;

    private final int blastRange;
    private final PlayerAgent owner;
    private final DamageSource source;
    private double duration = DURATION_SECONDS;
    private final Set<Position> area = new LinkedHashSet<>();
    private final List<Position> brokenBlocks = new ArrayList<>();
    private final List<BlastMarker> markers = new ArrayList<>();

    Explosion(Position center, int blastRange, PlayerAgent owner, DamageSource source) {
        super(center);
        this.blastRange = blastRange;
        this.owner = Objects.requireNonNull(owner, "owner");
        this.source = Objects.requireNonNull(source, "source");
    }

    /**
     * Computes the area from the tiles as they are now and draws it. Blocks are only recorded:
     * in a chain, every blast is measured before any block breaks, so no blast slips through a
     * block that another blast of the same chain is destroying.
     */
    void spread(GameWorld world) {
        area.add(position); // F03.2 #1: up, down, left, right, and the center
        for (Direction d : Direction.values()) {
            spreadTowards(d, world);
        }
        for (Position p : area) {
            BlastMarker marker = new BlastMarker(p);
            markers.add(marker);
            world.spawn(marker);
        }
    }

    private void spreadTowards(Direction d, GameWorld world) {
        for (int i = 1; i <= blastRange; i++) {
            Position p = position.translate(d, i);
            if (!world.inBounds(p)) {
                return;
            }
            switch (world.tileAt(p).onExplosion(source)) {
                case CONTINUE -> area.add(p); // F03.2 #13, #14
                case STOP -> {
                    return; // F03.2 #2, #7, #10: the block is not part of the area
                }
                case DESTROY -> {
                    brokenBlocks.add(p); // F03.2 #8, #9, #11
                    return;
                }
            }
        }
    }

    /** Breaks the blocks the blast stopped on (F03.2 #8, #11). */
    void destroyBlocks(GameWorld world) {
        brokenBlocks.forEach(world::destroyBlock);
    }

    /** Hits everything standing on the area (F03.2 #3). */
    void damage(GameWorld world) {
        for (Position p : area) {
            world.damageAt(p, source);
        }
    }

    @Override
    public void update(double dt, GameWorld world) {
        duration -= dt;
        if (duration <= EPSILON) {
            markers.forEach(BlastMarker::deactivate);
            deactivate();
            return;
        }
        damage(world);
    }

    /** The tiles of the blast; blocks are never part of it. */
    public Set<Position> area() {
        return Collections.unmodifiableSet(area);
    }

    public int blastRange() {
        return blastRange;
    }

    /** Seconds left (F03.1). */
    public double duration() {
        return duration;
    }

    public PlayerAgent owner() {
        return owner;
    }

    public DamageSource source() {
        return source;
    }

    @Override
    public EntityKind kind() {
        return EntityKind.EXPLOSION;
    }

    @Override
    public SpriteId sprite() {
        return SpriteId.EXPLOSION;
    }
}
