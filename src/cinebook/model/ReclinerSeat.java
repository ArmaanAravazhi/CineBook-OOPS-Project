package cinebook.model;

public class ReclinerSeat extends Seat {
    public static final double MULTIPLIER = 2.2;

    public ReclinerSeat(String seatId, int row, int col, double basePrice) {
        super(seatId, row, col, basePrice);
    }

    @Override
    public double calculatePrice() {
        return basePrice * MULTIPLIER;
    }

    @Override
    public String getType() {
        return Seat.RECLINER;
    }
}
