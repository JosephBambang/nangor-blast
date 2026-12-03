package nangorblast.engine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.Command;
import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Difficulty;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.EventBus;
import nangorblast.core.GameState;
import nangorblast.core.GameWorld;
import nangorblast.core.Grid;
import nangorblast.core.Hostile;
import nangorblast.core.MapData;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.Rules;
import nangorblast.core.Tile;
import nangorblast.core.event.Events;

/**
 * One running game: the model behind every view (F00.1). Implements {@link GameWorld} for the
 * streams. Only the {@code game-loop} thread touches it, so it has no locks.
 */
public final class Game implements GameWorld {

    private static final Logger LOG = LoggerFactory.getLogger(Game.class);

    private final MapData currentMap;
    /** F00.1 {@code blocks}: blocks are tiles of this grid. */
    private final Grid<Tile> tiles;
    private final List<PlayerAgent> players = new ArrayList<>();
    /** F00.1 {@code enemies}, {@code bombs}, {@code explosions}, {@code powerUps}: one list per kind. */
    private final Map<EntityKind, List<Entity>> entities = new EnumMap<>(EntityKind.class);
    private final EventBus events = new EventBus();
    private final Random random;
    private final ScoreKeeper score;
    private final GameTimer timer;
    private GameState gameState = GameState.MENU;
    private final Difficulty difficulty;
    private long nextActivationId = 1;
    /** A number per entity on the map, so that views can follow it from snapshot to snapshot. */
    private final Map<Entity, Long> viewIds = new IdentityHashMap<>();
    private long nextViewId = 1;

    Game(MapData map, Random random, double timerSeconds) {
        this(map, random, timerSeconds, Difficulty.DEFAULT);
    }

    Game(MapData map, Random random, double timerSeconds, Difficulty difficulty) {
        this.difficulty = Objects.requireNonNull(difficulty, "difficulty");
        this.currentMap = Objects.requireNonNull(map, "map");
        this.tiles = map.tiles();
        this.random = Objects.requireNonNull(random, "random");
        this.timer = new GameTimer(timerSeconds);
        this.score = new ScoreKeeper(events);
        for (EntityKind kind : EntityKind.values()) {
            entities.put(kind, new ArrayList<>());
        }
    }

    // ---- F00.1 attributes ----------------------------------------------------------------

    public MapData currentMap() {
        return currentMap;
    }

    /** The first player (F00.1 {@code player}). */
    public PlayerAgent player() {
        return players.get(0);
    }

    /** Normal Enemies, Hatchlings, and the boss. */
    public List<Entity> enemies() {
        List<Entity> result = new ArrayList<>(entities(EntityKind.ENEMY));
        result.addAll(entities(EntityKind.BOSS));
        return result;
    }

    public List<Entity> bombs() {
        return entities(EntityKind.BOMB);
    }

    public List<Entity> explosions() {
        return entities(EntityKind.EXPLOSION);
    }

    public Grid<Tile> blocks() {
        return tiles;
    }

    public List<Entity> powerUps() {
        return entities(EntityKind.POWER_UP);
    }

    public int score() {
        return score.score();
    }

    /** Whole seconds left, rounded up (F00.1 {@code timer}). */
    public int timer() {
        return timer.secondsLeft();
    }

    /** The mode of this game (BXX). */
    public Difficulty difficulty() {
        return difficulty;
    }

    public GameState gameState() {
        return gameState;
    }

    // ---- engine operations ----------------------------------------------------------------

    void setGameState(GameState state) {
        if (state != gameState) {
            LOG.info("Game state {} -> {}", gameState, state);
            gameState = state;
        }
    }

    void addPlayer(PlayerAgent player) {
        Entity body = player.asEntity();
        if (body.asPlayer().orElse(null) != player) {
            throw new IllegalStateException(body + " must return itself from asPlayer()");
        }
        players.add(player);
        spawn(body);
    }

    ScoreKeeper scoreKeeper() {
        return score;
    }

    GameTimer gameTimer() {
        return timer;
    }

    /** Runs a player command if that player exists and is still in the game. */
    void execute(Command command) {
        playerById(command.playerId())
                .filter(p -> !p.isOutOfLives())
                .ifPresent(p -> command.execute(p, this));
    }

    Optional<PlayerAgent> playerById(int id) {
        return players.stream().filter(p -> p.playerId() == id).findFirst();
    }

    /**
     * One step of the game process (F09.3): player, then enemy loop, then bomb and map loop;
     * then contacts, cleanup, and the game-over check (F09.4). Does nothing unless PLAYING,
     * which is how pause freezes every timer (F09.5).
     */
    void tick(double dt) {
        if (gameState != GameState.PLAYING) {
            return;
        }
        if (difficulty.timed()) {
            timer.advance(dt); // Creative (BXX) has no time limit
        }
        for (EntityKind kind : EntityKind.values()) {
            // Copy: an update may spawn entities (chain explosions, Hatchlings).
            for (Entity entity : List.copyOf(entities.get(kind))) {
                if (entity.isActive()) {
                    entity.update(dt, this);
                }
            }
        }
        resolveContacts();
        removeInactive();
        EndCondition.evaluate(this).ifPresent(this::finish);
    }

    /** Enemy contact (F01.2.2 #1) and power-up pickup (F06.3 #1) for every player still in the game. */
    private void resolveContacts() {
        for (PlayerAgent player : players) {
            Entity body = player.asEntity();
            if (!body.isActive() || player.isOutOfLives()) {
                continue;
            }
            for (Entity other : entitiesAt(player.position())) {
                if (other == body) {
                    continue;
                }
                Optional<Hostile> hostile = other.asHostile();
                if (hostile.isPresent() && hostile.get().dealsContactDamage()) {
                    body.onHit(DamageSource.of(DamageKind.ENEMY_CONTACT, nextActivationId()), this);
                }
                other.asCollectible().ifPresent(c -> c.collect(player, this));
            }
        }
    }

    /** The number of {@code entity} in snapshots. */
    long viewId(Entity entity) {
        return viewIds.get(entity);
    }

    private void removeInactive() {
        viewIds.keySet().removeIf(e -> !e.isActive());
        for (List<Entity> list : entities.values()) {
            list.removeIf(e -> !e.isActive());
        }
    }

    private void finish(GameState result) {
        if (result == GameState.WIN && difficulty.timed()) { // Creative (BXX) gets no win bonus
            int lives = players.stream().mapToInt(p -> Math.max(0, p.lives())).sum();
            score.applyWinBonus(lives, timer.secondsLeft());
        }
        setGameState(result);
        events.publish(new Events.GameEnded(result == GameState.WIN, score.score()));
    }

    // ---- GameWorld ------------------------------------------------------------------------

    @Override
    public int width() {
        return tiles.width();
    }

    @Override
    public int height() {
        return tiles.height();
    }

    @Override
    public boolean inBounds(Position p) {
        return tiles.inBounds(p);
    }

    @Override
    public Tile tileAt(Position p) {
        return tiles.get(p);
    }

    @Override
    public boolean isWalkable(Position p) {
        return inBounds(p) && tiles.get(p).isWalkable();
    }

    @Override
    public boolean isBlocked(Position p, Entity mover) {
        if (!isWalkable(p)) {
            return true;
        }
        for (Entity e : entitiesAt(p)) {
            if (e != mover && e.blocks(mover)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<Entity> entitiesAt(Position p) {
        List<Entity> result = new ArrayList<>();
        for (List<Entity> list : entities.values()) {
            for (Entity e : list) {
                if (e.isActive() && e.position().equals(p)) {
                    result.add(e);
                }
            }
        }
        return result;
    }

    @Override
    public List<Entity> entities(EntityKind kind) {
        List<Entity> result = new ArrayList<>();
        for (Entity e : entities.get(kind)) {
            if (e.isActive()) {
                result.add(e);
            }
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public List<PlayerAgent> players() {
        return Collections.unmodifiableList(players);
    }

    @Override
    public void spawn(Entity entity) {
        Objects.requireNonNull(entity, "entity");
        entities.get(entity.kind()).add(entity);
        viewIds.put(entity, nextViewId++);
        LOG.debug("Spawned {}", entity);
    }

    @Override
    public void destroyBlock(Position p) {
        Tile before = tiles.get(p);
        Tile after = before.afterDestroyed();
        if (after != before) {
            tiles.set(p, after);
            events.publish(new Events.BlockDestroyed(p));
        }
    }

    @Override
    public void damageAt(Position p, DamageSource source) {
        for (Entity e : entitiesAt(p)) {
            e.onHit(source, this);
        }
    }

    @Override
    public Optional<Position> nearestFreeTile(Position from, Entity mover) {
        // Breadth-first over walkable tiles, nearest first (F01.2.4 #3).
        Deque<Position> queue = new ArrayDeque<>();
        Set<Position> seen = new HashSet<>();
        queue.add(from);
        seen.add(from);
        while (!queue.isEmpty()) {
            Position p = queue.poll();
            if (isWalkable(p) && isFree(p, mover)) {
                return Optional.of(p);
            }
            for (Position n : tiles.neighbors(p)) {
                if (isWalkable(n) && seen.add(n)) {
                    queue.add(n);
                }
            }
        }
        return Optional.empty();
    }

    private boolean isFree(Position p, Entity mover) {
        for (Entity e : entitiesAt(p)) {
            if (e != mover) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Position exitPosition() {
        return currentMap.exit();
    }

    @Override
    public long nextActivationId() {
        return nextActivationId++;
    }

    @Override
    public Random random() {
        return random;
    }

    @Override
    public EventBus events() {
        return events;
    }

    /** F00.2 #6. */
    static double initialTimer() {
        return Rules.START_TIMER_SECONDS;
    }
}
