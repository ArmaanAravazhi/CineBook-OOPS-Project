package cinebook.exception;

public class ShowNotFoundException extends Exception {
    private static final long serialVersionUID = 1L;

    public ShowNotFoundException() {
        super("Show not found.");
    }

    public ShowNotFoundException(String message) {
        super(message);
    }

    public ShowNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
