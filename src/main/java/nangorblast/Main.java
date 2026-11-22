package nangorblast;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.InvalidConfigException;
import nangorblast.engine.GameConfig;
import nangorblast.engine.GameLoop;
import nangorblast.engine.GameSession;
import nangorblast.engine.Runner;
import nangorblast.engine.Wiring;
import nangorblast.view.cli.CliView;
import nangorblast.view.gui.GuiLauncher;

/**
 * Entry point. Usage: {@code nangor-blast [--gui] [--terminal auto|text|window] [--config FILE]}.
 * Messages here go to stderr only before the terminal screen opens or after it closes.
 */
public final class Main {

    private static final Logger LOG = LoggerFactory.getLogger(Main.class);

    private Main() {
    }

    public static void main(String[] args) {
        boolean gui = false;
        CliView.Mode mode = CliView.Mode.AUTO;
        Path configPath = GameConfig.DEFAULT_PATH;
        try {
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--gui" -> gui = true;
                    case "--terminal" -> mode = CliView.Mode.valueOf(value(args, ++i).toUpperCase(Locale.ROOT));
                    case "--config" -> configPath = Path.of(value(args, ++i));
                    default -> throw new IllegalArgumentException("Unknown option " + args[i]);
                }
            }
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.err.println("Usage: nangor-blast [--gui] [--terminal auto|text|window] [--config FILE]");
            System.exit(2);
            return;
        }

        GameConfig config;
        try {
            config = GameConfig.load(configPath);
        } catch (InvalidConfigException e) {
            LOG.error("Invalid configuration", e);
            System.err.println("Configuration error: " + e.getMessage());
            System.exit(1);
            return;
        }

        GameSession session = GameSession.fromConfig(Wiring.defaultModules(), config);
        GameLoop loop = new GameLoop(session, config.tickRate());
        LOG.info("Starting Nangor Blast ({}), config {}", gui ? "GUI" : "CLI " + mode, configPath.toAbsolutePath());

        int exitCode = 0;
        try {
            if (gui) {
                GuiLauncher.launch(loop, config);
            } else {
                runCli(loop, config, mode);
            }
        } catch (IOException e) {
            LOG.error("Cannot open the {}", gui ? "game window" : "terminal", e);
            System.err.println("Cannot open the " + (gui ? "game window" : "terminal") + ": " + e.getMessage());
            exitCode = 1;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            exitCode = 1;
        }
        if (loop.failure().isPresent()) {
            System.err.println("The game stopped because of an error; see logs/nangor-blast.log");
            exitCode = 1;
        }
        LOG.info("Exiting with code {}", exitCode);
        System.exit(exitCode);
    }

    private static void runCli(GameLoop loop, GameConfig config, CliView.Mode mode)
            throws IOException, InterruptedException {
        CliView view = CliView.open(mode);
        Runner.run(loop, view, view, config.renderFps());
    }

    private static String value(String[] args, int i) {
        if (i >= args.length) {
            throw new IllegalArgumentException("Missing value for " + args[i - 1]);
        }
        return args[i];
    }
}
