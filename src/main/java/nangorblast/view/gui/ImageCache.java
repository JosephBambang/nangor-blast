package nangorblast.view.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.transform.Transform;

/**
 * Pictures that are drawn once and then only copied, so that a frame does not draw every brick
 * and icicle of 140 tiles again. Used only on the JavaFX thread.
 */
final class ImageCache {

    /** Twice the size, so the picture stays sharp on a screen with display scaling. */
    private static final double SCALE = 2;

    /**
     * @param name  what is drawn
     * @param variant which version of it
     */
    private record Key(String name, int variant) {
    }

    private final Map<Key, Image> images = new HashMap<>();

    /** Copies a picture of the given size to ({@code x}, {@code y}); {@code painter} draws it the first time. */
    void draw(GraphicsContext g, String name, int variant, double x, double y, double width, double height,
              Consumer<GraphicsContext> painter) {
        Image image = images.computeIfAbsent(new Key(name, variant), key -> render(width, height, painter));
        g.drawImage(image, x, y, width, height);
    }

    private static Image render(double width, double height, Consumer<GraphicsContext> painter) {
        Canvas canvas = new Canvas(width, height);
        painter.accept(canvas.getGraphicsContext2D());
        SnapshotParameters parameters = new SnapshotParameters();
        parameters.setFill(Color.TRANSPARENT);
        parameters.setTransform(Transform.scale(SCALE, SCALE));
        return canvas.snapshot(parameters, null);
    }
}
