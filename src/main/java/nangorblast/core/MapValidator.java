package nangorblast.core;

/** Checks a loaded map against F00.3 (W-02). Implemented by the world stream. */
public interface MapValidator {

    /**
     * @throws InvalidMapException naming the first rule the map breaks
     */
    void validate(MapData map) throws InvalidMapException;
}
