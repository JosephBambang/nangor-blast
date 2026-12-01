package nangorblast.engine;

import java.util.List;

import nangorblast.editor.MapEditor;
import nangorblast.enemy.DefaultEnemyFactory;
import nangorblast.player.DefaultPlayerFactory;
import nangorblast.world.MapRulesValidator;
import nangorblast.world.PowerUpDropSystem;
import nangorblast.world.TextMapLoader;

/** The one place that names concrete stream classes; everything else sees the {@code core} interfaces. */
public final class Wiring {

    private Wiring() {
    }

    public static GameModules defaultModules() {
        return new GameModules(new TextMapLoader(), new MapRulesValidator(), new DefaultPlayerFactory(),
                new DefaultEnemyFactory(), List.of(new PowerUpDropSystem()), new MapEditor());
    }
}
