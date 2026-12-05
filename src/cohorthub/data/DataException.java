package cohorthub.data;

/**
 * Thrown when a data file cannot be read or written at all
 * (file missing, no permission, disk error).
 * Single bad lines inside a file do NOT throw this: they are skipped and reported.
 */
public class DataException extends Exception {

    public DataException(String message, Throwable cause) {
        super(message, cause);
    }
}
