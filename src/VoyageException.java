public class VoyageException extends Exception {
    private static final long serialVersionUID = 1L;

    public VoyageException(String message) {
        super(message);
    }

    public VoyageException(String message, Throwable cause) {
        super(message, cause);
    }
}
