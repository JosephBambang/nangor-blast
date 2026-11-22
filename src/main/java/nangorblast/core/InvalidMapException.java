package nangorblast.core;

/** A map was read but breaks a rule of F00.3; the game must not start (F00.3 #7). */
public class InvalidMapException extends NangorBlastException {

    private static final long serialVersionUID = 1L;

    public InvalidMapException(String message) {
        super(message);
    }
}
