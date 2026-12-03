package cinebook.model;

public class SeatFactory {
    public static final double DEFAULT_BASE_PRICE = 200.0;

    private SeatFactory() {
    }

    public static Seat createSeat(String type, int row, int col) {
        return createSeat(type, row, col, DEFAULT_BASE_PRICE);
    }

    public static Seat createSeat(String type, int row, int col, double basePrice) {
        if (type == null) {
            throw new IllegalArgumentException("Seat type cannot be null");
        }
        String seatId = buildSeatId(row, col);
        if (type.equalsIgnoreCase(Seat.REGULAR)) {
            return new RegularSeat(seatId, row, col, basePrice);
        } else if (type.equalsIgnoreCase(Seat.PREMIUM)) {
            return new PremiumSeat(seatId, row, col, basePrice);
        } else if (type.equalsIgnoreCase(Seat.RECLINER)) {
            return new ReclinerSeat(seatId, row, col, basePrice);
        }
        throw new IllegalArgumentException("Unknown seat type: " + type);
    }

    private static String buildSeatId(int row, int col) {
        StringBuffer sb = new StringBuffer();
        sb.append((char) ('A' + row));
        sb.append(col + 1);
        return sb.toString();
    }
}
