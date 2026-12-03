package cinebook.model;

public class SeatCluster implements Comparable<SeatCluster> {
    private final int row;
    private final int startCol;
    private final int count;
    private final double centerDistance;

    public SeatCluster(int row, int startCol, int count, double centerDistance) {
        this.row = row;
        this.startCol = startCol;
        this.count = count;
        this.centerDistance = centerDistance;
    }

    public int getRow() {
        return row;
    }

    public int getStartCol() {
        return startCol;
    }

    public int getCount() {
        return count;
    }

    public double getCenterDistance() {
        return centerDistance;
    }

    // Ascending by distance to the auditorium centre; ties broken by row, then column.
    @Override
    public int compareTo(SeatCluster other) {
        int byDistance = Double.compare(this.centerDistance, other.centerDistance);
        if (byDistance != 0) {
            return byDistance;
        }
        if (this.row != other.row) {
            return this.row < other.row ? -1 : 1;
        }
        if (this.startCol != other.startCol) {
            return this.startCol < other.startCol ? -1 : 1;
        }
        return 0;
    }

    @Override
    public String toString() {
        return "Row " + (char) ('A' + row) + ", seats " + (startCol + 1) + "-"
                + (startCol + count) + " (" + count + " seat"
                + (count == 1 ? "" : "s") + ", distance "
                + String.format("%.2f", centerDistance) + ")";
    }
}
