package cinebook.model;

public class PremiumSeat extends Seat {
    public static final double MULTIPLIER = 1.5;

    public PremiumSeat(String seatId, int row, int col, double basePrice) {
        super(seatId, row, col, basePrice);
    }

    @Override
    public double calculatePrice() {
        return basePrice * MULTIPLIER;
    }

    @Override
    public String getType() {
        return Seat.PREMIUM;
    }
}
