package nangorblast.core;

import java.io.IOException;

/** Draws snapshots (MVC view). A view never changes the model. */
public interface View extends AutoCloseable {

    void render(GameSnapshot snapshot) throws IOException;

    @Override
    void close() throws IOException;
}
