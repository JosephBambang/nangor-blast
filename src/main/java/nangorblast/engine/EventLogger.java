package nangorblast.engine;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.GameEvent;
import nangorblast.core.GameSystem;
import nangorblast.core.GameWorld;

/** Writes every game event to the log file (spec Pedoman 7: observable from the start). */
final class EventLogger implements GameSystem {

    private static final Logger LOG = LoggerFactory.getLogger("nangorblast.events");

    @Override
    public void install(GameWorld world) {
        world.events().subscribe(GameEvent.class, event -> LOG.info("{}", event));
    }
}
