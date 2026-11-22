package nangorblast.core.fake;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import nangorblast.core.DamageSource;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.EventBus;
import nangorblast.core.GameEvent;
import nangorblast.core.GameWorld;
import nangorblast.core.Grid;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.Tile;

/**
 * A small in-memory {@link GameWorld} for stream unit tests. Streams may import only
 * {@code core}, so they test against this instead of the engine's {@code Game}.
 *
 * <pre>{@code
 * FakeWorld world = FakeWorld.of(
 *     "#####",
 *     "#..D#",
 *     "#####");
 * world.spawn(myBomb);
 * world.tick(0.5);           // updates every entity once
 * world.published(BombExploded.class);
 * }</pre>
 *
 * Map symbols: {@code # D R . I X} (see {@link FakeTile}); {@code X} also sets the exit.
 */
public final class FakeWorld implements GameWorld {

    private final Grid<Tile> tiles;
    private final List<Entity> entities = new ArrayList<>();
    private final List<PlayerAgent> players = new ArrayList<>();
    private final EventBus events = new EventBus();
    private final List<GameEvent> published = new ArrayList<>();
    private final Random random = new Random(42);
    private Position exit = new Position(0, 0);
    private long nextActivation = 1;

    private FakeWorld(Grid<Tile> tiles) {
        this.tiles = tiles;
        events.subscribe(GameEvent.class, published::add);
    }

    public static FakeWorld of(String... rows) {
        Grid<Tile> grid = Grid.of(rows[0].length(), rows.length, p -> FakeTile.fromSymbol(rows[p.y()].charAt(p.x())));
        FakeWorld world = new FakeWorld(grid);
        for (Position p : grid.positions()) {
            if (rows[p.y()].charAt(p.x()) == 'X') {
                world.exit = p;
            }
        }
        return world;
    }

    /** Adds a player; it must extend {@link Entity}. */
    public void addPlayer(PlayerAgent player) {
        players.add(player);
        spawn(player.asEntity());
    }

    /** Updates every active entity once, in {@link EntityKind} order, then drops inactive ones. */
    public void tick(double dt) {
        List<Entity> ordered = new ArrayList<>(entities);
        ordered.sort((a, b) -> a.kind().compareTo(b.kind()));
        for (Entity e : ordered) {
            if (e.isActive()) {
                e.update(dt, this);
            }
        }
        entities.removeIf(e -> !e.isActive());
    }

    /** Every event published so far. */
    public List<GameEvent> published() {
        return Collections.unmodifiableList(published);
    }

    /** Published events of one type. */
    public <E extends GameEvent> List<E> published(Class<E> type) {
        return published.stream().filter(type::isInstance).map(type::cast).toList();
    }

    public void setTile(Position p, Tile tile) {
        tiles.set(p, tile);
    }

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
        return !isWalkable(p) || entitiesAt(p).stream().anyMatch(e -> e != mover && e.blocks(mover));
    }

    @Override
    public List<Entity> entitiesAt(Position p) {
        return entities.stream().filter(e -> e.isActive() && e.position().equals(p)).toList();
    }

    @Override
    public List<Entity> entities(EntityKind kind) {
        return entities.stream().filter(e -> e.isActive() && e.kind() == kind).toList();
    }

    @Override
    public List<PlayerAgent> players() {
        return Collections.unmodifiableList(players);
    }

    @Override
    public void spawn(Entity entity) {
        entities.add(entity);
    }

    @Override
    public void destroyBlock(Position p) {
        Tile before = tiles.get(p);
        Tile after = before.afterDestroyed();
        if (after != before) {
            tiles.set(p, after);
            events.publish(new nangorblast.core.event.Events.BlockDestroyed(p));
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
        Deque<Position> queue = new ArrayDeque<>(List.of(from));
        Set<Position> seen = new HashSet<>(List.of(from));
        while (!queue.isEmpty()) {
            Position p = queue.poll();
            if (isWalkable(p) && entitiesAt(p).stream().allMatch(e -> e == mover)) {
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

    @Override
    public Position exitPosition() {
        return exit;
    }

    @Override
    public long nextActivationId() {
        return nextActivation++;
    }

    @Override
    public Random random() {
        return random;
    }

    @Override
    public EventBus events() {
        return events;
    }
}
