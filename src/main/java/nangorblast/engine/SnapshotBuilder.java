package nangorblast.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import nangorblast.core.Entity;
import nangorblast.core.EntityKind;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.BossHud;
import nangorblast.core.GameSnapshot.PlayerHud;
import nangorblast.core.Hostile;
import nangorblast.core.PlayerAgent;
import nangorblast.core.Position;
import nangorblast.core.SpriteId;

/** Copies the model into an immutable {@link GameSnapshot} at the end of a tick. */
final class SnapshotBuilder {

    private SnapshotBuilder() {
    }

    /** The map part of a snapshot. */
    record MapView(int width, int height, List<SpriteId> cells, List<PlayerHud> players,
                   Optional<BossHud> boss, int score, int timeLeft) {
        static final MapView EMPTY = new MapView(0, 0, List.of(), List.of(), Optional.empty(), 0, 0);
    }

    static MapView mapView(Game game) {
        int width = game.width();
        int height = game.height();
        SpriteId[] top = new SpriteId[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                top[y * width + x] = game.tileAt(new Position(x, y)).sprite();
            }
        }
        for (EntityKind kind : EntityKind.values()) {
            for (Entity e : game.entities(kind)) {
                Position p = e.position();
                if (!game.inBounds(p)) {
                    continue;
                }
                int i = p.y() * width + p.x();
                SpriteId sprite = e.sprite();
                if (sprite.layer() > top[i].layer()) {
                    top[i] = sprite;
                }
            }
        }

        List<PlayerHud> players = new ArrayList<>();
        for (PlayerAgent p : game.players()) {
            players.add(new PlayerHud(p.playerId(), Math.max(0, p.lives()), p.selectedBomb(), p.isRemoteUnlocked(),
                    p.bombCapacity(), p.blastRange(), p.isInvulnerable()));
        }

        Optional<BossHud> boss = game.entities(EntityKind.BOSS).stream()
                .map(Entity::asHostile)
                .flatMap(Optional::stream)
                .filter(Hostile::isBoss)
                .findFirst()
                .map(h -> new BossHud(h.health(), h.maxHealth(), h.phase(), h.isVulnerable()));

        return new MapView(width, height, List.of(top), players, boss, game.score(), game.timer());
    }
}
