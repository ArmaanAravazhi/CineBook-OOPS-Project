package cinebook.service;

public interface DiscountStrategy {
    /**
     * Returns the discount AMOUNT to deduct from the given subtotal
     * (never more than the subtotal itself).
     */
    double applyDiscount(double subtotal);
}
