package cinebook.service;

public class FlatDiscount implements DiscountStrategy {
    private final double amount;

    public FlatDiscount(double amount) {
        this.amount = amount;
    }

    @Override
    public double applyDiscount(double subtotal) {
        return amount > subtotal ? subtotal : amount;
    }

    @Override
    public String toString() {
        return "Flat discount of " + amount;
    }
}
