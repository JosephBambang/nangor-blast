package nangorblast.core;

/** A map file cannot be read or parsed, for example an I/O error or an unknown symbol. */
public class MapLoadException extends NangorBlastException {

    private static final long serialVersionUID = 1L;

    public MapLoadException(String message) {
        super(message);
    }

    public MapLoadException(String message, Throwable cause) {
        super(message, cause);
    }
}
