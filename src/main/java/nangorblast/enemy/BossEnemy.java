package nangorblast.enemy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.SpriteId;
import nangorblast.core.event.Events;

/**
 * Base class of a boss (F05.3.1). Every boss runs the same attack cycle, kept in
 * {@link AttackPhase} (State pattern):
 * <ol>
 *   <li>IDLE: waits until a player enters the {@link Arena}, then picks an attack at random
 *       from those that {@link AttackPattern#canUse can be used}, never the same one twice in a
 *       row while another is usable (rules 1 to 3).</li>
 *   <li>WARNING, 1 s: turns to the player, fixes the target, and marks the target tiles with
 *       {@code !} (rules 4 and 5).</li>
 *   <li>ATTACKING, the attack's duration: a player on a target tile loses one life, once per
 *       activation (rule 6).</li>
 *   <li>COOLDOWN, 5 s: vulnerable for the first 4 s if the attack
 *       {@link AttackPattern#makesVulnerable makes it vulnerable} (rule 7, Aturan Umum Boss 4).</li>
 * </ol>
 * The boss enters phase 2 at half health (Aturan Umum Boss 3) and takes damage from
 * explosions only while vulnerable: 1 from Normal and Remote Bombs, 2 from a Pumped Bomb
 * (Aturan Umum Boss 5).
 */
public abstract class BossEnemy extends Enemy {

    private static final Logger LOG = LoggerFactory.getLogger(BossEnemy.class);

    public static final double WARNING_SECONDS = 1.0;
    public static final double COOLDOWN_SECONDS = 5.0;
    public static final double VULNERABLE_SECONDS = 4.0;
    /** Pause between a player entering the arena and the first warning. */
    public static final double FIRST_ATTACK_DELAY = 1.0;
    /** Pause before trying again when no attack can be used. */
    public static final double RETRY_DELAY = 0.5;
    /** The boss only moves during attacks; this is a placeholder for {@link Enemy#speed}. */
    private static final double BASE_SPEED = 1.0;
    /** Tolerance for timers, so that ten ticks of 0.1 s count as one full second. */
    private static final double EPSILON = 1e-9;

    protected int currentPhase = 1;
    protected AttackPattern attackPattern;
    /** Seconds left in the current cooldown before the next attack (F05.3.1 attribute). */
    protected double attackCooldown;
    protected boolean vulnerable;
    protected AttackPhase attackPhase = AttackPhase.IDLE;
    protected List<Position> targetTiles = List.of();
    protected final List<AttackPattern> attacks;
    protected final Arena arena;

    private AttackPattern lastAttack;
    private boolean engaged;
    private boolean contactDamage = true;
    private double phaseTimer;
    private double vulnerableTimer;
    private long activationId;
    private final Set<Integer> hitPlayers = new HashSet<>();
    private final List<AttackMarker> markers = new ArrayList<>();
    private final Deque<Position> movePath = new ArrayDeque<>();
    private double moveStepSeconds;
    private double moveTimer;

    protected BossEnemy(Position position, int maxHealth, Arena arena, List<AttackPattern> attacks) {
        super(position, maxHealth, BASE_SPEED, Rules.SCORE_BOSS);
        this.arena = Objects.requireNonNull(arena, "arena");
        this.attacks = List.copyOf(attacks);
    }

    // ---- attack cycle --------------------------------------------------------------------

    @Override
    public void update(double dt, GameWorld world) {
        switch (attackPhase) {
            case IDLE -> updateIdle(dt, world);
            case WARNING -> {
                phaseTimer -= dt;
                if (phaseTimer <= EPSILON) {
                    activate(world);
                }
            }
            case ATTACKING -> {
                advanceMovement(dt, world);
                hitPlayersInArea(world);
                phaseTimer -= dt;
                if (phaseTimer <= EPSILON) {
                    finishAttack(world);
                }
            }
            case COOLDOWN -> {
                attackCooldown = Math.max(0, attackCooldown - dt);
                vulnerableTimer = Math.max(0, vulnerableTimer - dt);
                vulnerable = vulnerableTimer > EPSILON;
                if (attackCooldown <= EPSILON) {
                    attackPhase = AttackPhase.IDLE;
                    phaseTimer = 0;
                    updateIdle(0, world);
                }
            }
        }
    }

    private void updateIdle(double dt, GameWorld world) {
        if (!engaged) {
            if (world.players().stream().anyMatch(p -> isAlive(p) && arena.contains(p.position()))) {
                engaged = true;
                phaseTimer = FIRST_ATTACK_DELAY;
                LOG.debug("{} engaged", getClass().getSimpleName());
            }
            return;
        }
        phaseTimer -= dt;
        if (phaseTimer > EPSILON) {
            return;
        }
        AttackPattern next = chooseAttack(world);
        if (next == null) {
            phaseTimer = RETRY_DELAY;
            return;
        }
        beginWarning(next, world);
    }

    /**
     * A random usable attack, never {@code lastAttack} while another one is usable
     * (F05.3.1 rules 2 and 3), or null if none is usable.
     */
    protected AttackPattern chooseAttack(GameWorld world) {
        List<AttackPattern> usable = new ArrayList<>();
        for (AttackPattern a : attacks) {
            if (a.canUse(this, world)) {
                usable.add(a);
            }
        }
        if (usable.size() > 1) {
            usable.remove(lastAttack);
        }
        if (usable.isEmpty()) {
            return null;
        }
        return usable.get(world.random().nextInt(usable.size()));
    }

    private void beginWarning(AttackPattern pattern, GameWorld world) {
        attackPattern = pattern;
        nearestPlayer(world).ifPresent(p -> direction = towards(position, p.position()));
        pattern.aim(this, world);
        targetTiles = List.copyOf(pattern.targetTiles(this, world));
        placeMarkers(world, SpriteId.WARNING);
        attackPhase = AttackPhase.WARNING;
        phaseTimer = WARNING_SECONDS;
        LOG.debug("{} warns {} on {} tiles", getClass().getSimpleName(), pattern.name(), targetTiles.size());
    }

    private void activate(GameWorld world) {
        clearMarkers();
        attackPhase = AttackPhase.ATTACKING;
        phaseTimer = attackPattern.duration(currentPhase);
        activationId = world.nextActivationId();
        hitPlayers.clear();
        attackPattern.execute(this, world);
        placeMarkers(world, SpriteId.EXPLOSION);
        hitPlayersInArea(world);
    }

    private void finishAttack(GameWorld world) {
        clearMarkers();
        while (!movePath.isEmpty()) {
            stepAlongPath(world);
        }
        contactDamage = true;
        lastAttack = attackPattern;
        Optional<AttackPattern> followUp = attackPattern.followUp(this, world);
        if (followUp.isPresent()) {
            beginWarning(followUp.get(), world);
            return;
        }
        attackPhase = AttackPhase.COOLDOWN;
        attackCooldown = COOLDOWN_SECONDS;
        vulnerable = attackPattern.makesVulnerable();
        vulnerableTimer = vulnerable ? VULNERABLE_SECONDS : 0;
        targetTiles = List.of();
    }

    /** F05.3.1 rule 6 and F01.2.2 #2: each player is hit at most once per activation. */
    private void hitPlayersInArea(GameWorld world) {
        if (targetTiles.isEmpty()) {
            return;
        }
        for (PlayerAgent player : world.players()) {
            if (isAlive(player) && targetTiles.contains(player.position()) && hitPlayers.add(player.playerId())) {
                player.asEntity().onHit(DamageSource.of(DamageKind.BOSS_ATTACK, activationId), world);
            }
        }
    }

    private void placeMarkers(GameWorld world, SpriteId sprite) {
        for (Position p : targetTiles) {
            AttackMarker marker = new AttackMarker(p, sprite);
            markers.add(marker);
            world.spawn(marker);
        }
    }

    private void clearMarkers() {
        markers.forEach(AttackMarker::deactivate);
        markers.clear();
    }

    // ---- movement used by attacks --------------------------------------------------------

    /** Moves the boss to {@code target} at once, for example at the end of a jump. */
    public void moveTo(Position target) {
        movePath.clear();
        position = target;
    }

    /**
     * Walks the boss along {@code path} (adjacent tiles, not including its own tile), spread
     * evenly over the attack's duration. The boss ends on the last tile, or before the first
     * tile that something else blocked after the path was chosen.
     */
    public void moveAlong(List<Position> path, double seconds) {
        movePath.clear();
        movePath.addAll(path);
        moveStepSeconds = path.isEmpty() ? 0 : seconds / path.size();
        moveTimer = 0;
    }

    private void advanceMovement(double dt, GameWorld world) {
        if (movePath.isEmpty()) {
            return;
        }
        moveTimer += dt;
        while (!movePath.isEmpty() && moveTimer >= moveStepSeconds - EPSILON) {
            moveTimer -= moveStepSeconds;
            stepAlongPath(world);
        }
    }

    private void stepAlongPath(GameWorld world) {
        Position next = movePath.poll();
        if (world.isBlocked(next, this)) {
            movePath.clear(); // an enemy or a bomb got in the way
        } else {
            position = next;
        }
    }

    /** Turns contact damage off, for example while crawling (F05.3.5 Wall Crawl). Back on when the attack ends. */
    public void setContactDamage(boolean on) {
        contactDamage = on;
    }

    // ---- damage and phases ---------------------------------------------------------------

    @Override
    public void onHit(DamageSource source, GameWorld world) {
        int before = health;
        super.onHit(source, world);
        if (health == before) {
            return;
        }
        if (!isActive()) {
            clearMarkers();
            return;
        }
        if (currentPhase == 1 && health <= maxHealth / 2) {
            currentPhase = 2;
            LOG.debug("{} enters phase 2", getClass().getSimpleName());
            world.events().publish(new Events.BossPhaseChanged(2));
        }
    }

    /** Normal and Remote Bombs deal 1, a Pumped Bomb 2 (Aturan Umum Boss 5). */
    @Override
    protected int damageFrom(DamageSource source) {
        return source.bossDamage();
    }

    // ---- helpers for attacks -------------------------------------------------------------

    /** The closest player still in the game, if any. */
    public Optional<PlayerAgent> nearestPlayer(GameWorld world) {
        PlayerAgent best = null;
        for (PlayerAgent p : world.players()) {
            if (isAlive(p) && (best == null || position.manhattan(p.position()) < position.manhattan(best.position()))) {
                best = p;
            }
        }
        return Optional.ofNullable(best);
    }

    /** The direction that points most directly from {@code from} to {@code to}; horizontal on a tie. */
    public static Direction towards(Position from, Position to) {
        int dx = to.x() - from.x();
        int dy = to.y() - from.y();
        if (dx == 0 && dy == 0) {
            return Direction.DOWN;
        }
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx > 0 ? Direction.RIGHT : Direction.LEFT;
        }
        return dy > 0 ? Direction.DOWN : Direction.UP;
    }

    private static boolean isAlive(PlayerAgent p) {
        return !p.isOutOfLives() && p.asEntity().isActive();
    }

    // ---- Entity and Hostile --------------------------------------------------------------

    @Override
    public EntityKind kind() {
        return EntityKind.BOSS;
    }

    @Override
    public SpriteId sprite() {
        return vulnerable ? SpriteId.BOSS_VULNERABLE : SpriteId.BOSS;
    }

    @Override
    public boolean isBoss() {
        return true;
    }

    @Override
    public boolean isVulnerable() {
        return vulnerable;
    }

    @Override
    public int phase() {
        return currentPhase;
    }

    @Override
    public boolean dealsContactDamage() {
        return contactDamage;
    }

    public AttackPhase attackPhase() {
        return attackPhase;
    }

    public AttackPattern attackPattern() {
        return attackPattern;
    }

    public double attackCooldown() {
        return attackCooldown;
    }

    public List<Position> targetTiles() {
        return targetTiles;
    }

    public List<AttackPattern> attacks() {
        return attacks;
    }

    public Arena arena() {
        return arena;
    }

    public boolean isEngaged() {
        return engaged;
    }
}
