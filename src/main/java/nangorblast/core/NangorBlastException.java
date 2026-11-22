package nangorblast.core;

/** Base of the project's checked exceptions. */
public class NangorBlastException extends Exception {

    private static final long serialVersionUID = 1L;

    public NangorBlastException(String message) {
        super(message);
    }

    public NangorBlastException(String message, Throwable cause) {
        super(message, cause);
    }
}
