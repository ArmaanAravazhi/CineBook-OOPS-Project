package cinebook.exception;

public class InvalidCouponException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidCouponException() {
        super("Coupon is invalid or expired.");
    }

    public InvalidCouponException(String message) {
        super(message);
    }

    public InvalidCouponException(String message, Throwable cause) {
        super(message, cause);
    }
}
