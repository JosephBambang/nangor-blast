package nangorblast.enemy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import nangorblast.core.BombType;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameWorld;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;

/** A player for enemy tests: stands where the test puts it and records every hit. */
final class TestPlayer extends Entity implements PlayerAgent {

    final List<DamageSource> hits = new ArrayList<>();
    private int lives = 3;

    TestPlayer(Position position) {
        super(position);
    }

    void moveTo(Position p) {
        position = p;
    }

    @Override
    public void onHit(DamageSource source, GameWorld world) {
        hits.add(source);
        lives--;
    }

    @Override public EntityKind kind() { return EntityKind.PLAYER; }
    @Override public SpriteId sprite() { return SpriteId.PLAYER; }
    @Override public void update(double dt, GameWorld world) { }
    @Override public Optional<PlayerAgent> asPlayer() { return Optional.of(this); }
    @Override public int playerId() { return 1; }
    @Override public Direction direction() { return Direction.DOWN; }
    @Override public int lives() { return lives; }
    @Override public boolean isInvulnerable() { return false; }
    @Override public int bombCapacity() { return 1; }
    @Override public int activeBombs() { return 0; }
    @Override public int blastRange() { return 1; }
    @Override public double speed() { return 4; }
    @Override public boolean isRemoteUnlocked() { return false; }
    @Override public BombType selectedBomb() { return BombType.NORMAL; }
    @Override public void requestMove(Direction direction, GameWorld world) { }
    @Override public void placeBomb(GameWorld world) { }
    @Override public void selectBomb(BombType type) { }
    @Override public void detonateRemote(GameWorld world) { }
    @Override public void increaseBombCapacity() { }
    @Override public void increaseBlastRange() { }
    @Override public void increaseSpeed() { }
    @Override public void unlockRemote() { }
    @Override public void addLife() { lives++; }
}
