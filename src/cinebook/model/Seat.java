package cinebook.model;

public abstract class Seat implements Cloneable {
    public static final String REGULAR = "REGULAR";
    public static final String PREMIUM = "PREMIUM";
    public static final String RECLINER = "RECLINER";

    protected final String seatId;
    protected int row;
    protected int col;
    protected double basePrice;

    public Seat(String seatId, int row, int col, double basePrice) {
        this.seatId = seatId;
        this.row = row;
        this.col = col;
        this.basePrice = basePrice;
    }

    public abstract double calculatePrice();

    public abstract String getType();

    public String getSeatId() {
        return seatId;
    }

    public int getRow() {
        return row;
    }

    public void setRow(int row) {
        this.row = row;
    }

    public int getCol() {
        return col;
    }

    public void setCol(int col) {
        this.col = col;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(double basePrice) {
        this.basePrice = basePrice;
    }

    // Deep copy: all fields are primitives or immutable Strings, so a field-wise
    // copy via Object.clone() yields a fully independent Seat.
    @Override
    public Seat clone() {
        try {
            return (Seat) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError("Seat must be Cloneable");
        }
    }

    @Override
    public String toString() {
        return getType() + "[" + seatId + ", row=" + row + ", col=" + col
                + ", price=" + calculatePrice() + "]";
    }
}
