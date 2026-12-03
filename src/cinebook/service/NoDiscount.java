package cinebook.service;

public class NoDiscount implements DiscountStrategy {
    @Override
    public double applyDiscount(double subtotal) {
        return 0.0;
    }

    @Override
    public String toString() {
        return "No discount";
    }
}
