package nangorblast.bomb;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.BombType;
import nangorblast.core.DamageSource;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.fake.FakeWorld;
import nangorblast.player.Player;

/** Shared helpers for the bomb tests. */
final class Arsenal {

    static final double TICK = 0.1;

    private Arsenal() {
    }

    /** A player outside every blast of these tests; it is not part of the world. */
    static Player owner() {
        return new Player(1, new Position(0, 0), new BombFactory());
    }

    static Player ownerWithRange(int range) {
        Player player = owner();
        for (int i = 1; i < range; i++) {
            player.increaseBlastRange();
        }
        return player;
    }

    static Bomb place(FakeWorld world, BombType type, Player owner, int x, int y) {
        Bomb bomb = new BombFactory().create(type, owner, new Position(x, y));
        world.spawn(bomb);
        return bomb;
    }

    static Explosion explosion(FakeWorld world) {
        return (Explosion) world.entities(EntityKind.EXPLOSION).get(0);
    }

    static void run(FakeWorld world, double seconds) {
        for (int i = 0; i < Math.round(seconds / TICK); i++) {
            world.tick(TICK);
        }
    }

    /** Stands still and records every hit. */
    static final class Target extends Entity {
        final List<DamageSource> hits = new ArrayList<>();
        private final EntityKind kind;
        private final boolean blocking;

        Target(int x, int y) {
            this(x, y, EntityKind.ENEMY, true);
        }

        Target(int x, int y, EntityKind kind, boolean blocking) {
            super(new Position(x, y));
            this.kind = kind;
            this.blocking = blocking;
        }

        @Override
        public void onHit(DamageSource source, GameWorld world) {
            hits.add(source);
        }

        @Override
        public boolean blocks(Entity mover) {
            return blocking;
        }

        @Override
        public EntityKind kind() {
            return kind;
        }

        @Override
        public SpriteId sprite() {
            return SpriteId.ENEMY;
        }

        @Override
        public void update(double dt, GameWorld world) {
        }
    }
}
