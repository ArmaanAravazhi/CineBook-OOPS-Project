package cinebook.service;

public class PercentDiscount implements DiscountStrategy {
    private final double percent;

    public PercentDiscount(double percent) {
        this.percent = percent;
    }

    @Override
    public double applyDiscount(double subtotal) {
        return subtotal * percent / 100.0;
    }

    @Override
    public String toString() {
        return percent + "% discount";
    }
}
