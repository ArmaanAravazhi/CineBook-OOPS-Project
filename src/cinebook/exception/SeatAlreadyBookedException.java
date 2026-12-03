package cinebook.exception;

public class SeatAlreadyBookedException extends Exception {
    private static final long serialVersionUID = 1L;

    public SeatAlreadyBookedException() {
        super("Seat is already booked.");
    }

    public SeatAlreadyBookedException(String message) {
        super(message);
    }

    public SeatAlreadyBookedException(String message, Throwable cause) {
        super(message, cause);
    }
}
