package nangorblast.core;

/** A configuration file in {@code config/} is missing, unreadable, or has a bad value. */
public class InvalidConfigException extends NangorBlastException {

    private static final long serialVersionUID = 1L;

    public InvalidConfigException(String message) {
        super(message);
    }

    public InvalidConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
