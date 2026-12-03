package cinebook.exception;

public class OrphanSeatException extends Exception {
    private static final long serialVersionUID = 1L;

    public OrphanSeatException() {
        super("Selection would leave an isolated single seat.");
    }

    public OrphanSeatException(String message) {
        super(message);
    }

    public OrphanSeatException(String message, Throwable cause) {
        super(message, cause);
    }
}
