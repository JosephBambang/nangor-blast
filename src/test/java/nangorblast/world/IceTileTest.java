package nangorblast.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import nangorblast.bomb.BombFactory;
import nangorblast.core.BombType;
import nangorblast.core.DamageKind;
import nangorblast.core.DamageSource;
import nangorblast.core.Direction;
import nangorblast.core.MoveEffect;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;
import nangorblast.core.TileReaction;
import nangorblast.core.fake.FakeWorld;
import nangorblast.player.Player;

/** F07.3.4: the Ice Tile (W-04). How the player slides is covered by PlayerMovementTest. */
class IceTileTest {

    private final IceTile ice = new IceTile();

    @Test
    void makesAVisitorSlide() {
        Player player = new Player(1, new Position(0, 0), new BombFactory());
        assertEquals(MoveEffect.SLIDE, ice.onEnter(player), "F07.3.4 #2");
    }

    @Test
    void isWalkableAndLetsExplosionsThrough() {
        assertTrue(ice.isWalkable());
        assertEquals(TileReaction.CONTINUE, ice.onExplosion(DamageSource.of(DamageKind.EXPLOSION, 1)), "F03.2 #13");
        assertEquals(SpriteId.ICE, ice.sprite());
    }

    @Test
    void bombsAreNotAffected() {
        FakeWorld world = FakeWorld.of("I.I.");
        Player owner = new Player(1, new Position(0, 0), new BombFactory());
        var bomb = new BombFactory().create(BombType.REMOTE, owner, new Position(0, 0));
        world.setTile(bomb.position(), ice);
        world.spawn(bomb);
        world.tick(1.0);
        assertEquals(new Position(0, 0), bomb.position(), "F07.3.4 #5");
        bomb.kick(Direction.RIGHT);
        world.tick(0.125);
        assertEquals(new Position(1, 0), bomb.position(), "a kicked bomb keeps its own speed on ice");
    }
}
