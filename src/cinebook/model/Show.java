package cinebook.model;

import cinebook.exception.OrphanSeatException;
import cinebook.exception.SeatAlreadyBookedException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;

public class Show {
    private String showId;
    private Movie movie;
    private String showTime;
    private int rows;
    private int cols;
    private boolean[][] bookedSeats;
    private boolean[][] heldSeats;
    private double basePrice;

    public Show(String showId, Movie movie, String showTime, int rows, int cols, double basePrice) {
        this.showId = showId;
        this.movie = movie;
        this.showTime = showTime;
        this.rows = rows;
        this.cols = cols;
        this.basePrice = basePrice;
        this.bookedSeats = new boolean[rows][cols];
        this.heldSeats = new boolean[rows][cols];
    }

    private void checkBounds(int r, int c) {
        assert r >= 0 && r < rows && c >= 0 && c < cols
                : "Seat out of bounds: (" + r + "," + c + ")";
    }

    public synchronized boolean holdSeat(int r, int c) {
        checkBounds(r, c);
        if (bookedSeats[r][c] || heldSeats[r][c]) {
            return false;
        }
        heldSeats[r][c] = true;
        return true;
    }

    public synchronized void releaseSeat(int r, int c) {
        checkBounds(r, c);
        heldSeats[r][c] = false;
    }

    public synchronized void confirmSeat(int r, int c) throws SeatAlreadyBookedException {
        checkBounds(r, c);
        if (bookedSeats[r][c]) {
            throw new SeatAlreadyBookedException("Seat " + getSeatLabel(r, c)
                    + " is already booked for show " + showId);
        }
        bookedSeats[r][c] = true;
        heldSeats[r][c] = false;
    }

    public synchronized void freeBookedSeat(int r, int c) {
        checkBounds(r, c);
        bookedSeats[r][c] = false;
        heldSeats[r][c] = false;
    }

    public synchronized String getSeatTypeForRow(int r) {
        assert r >= 0 && r < rows : "Row out of bounds: " + r;
        if (r <= 1) {
            return Seat.REGULAR;
        } else if (r <= 3) {
            return Seat.PREMIUM;
        }
        return Seat.RECLINER;
    }

    public synchronized boolean isBooked(int r, int c) {
        checkBounds(r, c);
        return bookedSeats[r][c];
    }

    public synchronized boolean isHeld(int r, int c) {
        checkBounds(r, c);
        return heldSeats[r][c];
    }

    public synchronized boolean isAvailable(int r, int c) {
        checkBounds(r, c);
        return !bookedSeats[r][c] && !heldSeats[r][c];
    }

    // ------------------------------------------------- Smart cluster / anti-orphan

    private boolean occupiedAfter(int r, int c, boolean[] sel) {
        return bookedSeats[r][c] || heldSeats[r][c] || sel[c];
    }

    private boolean occupiedBefore(int r, int c, boolean[] sel) {
        return bookedSeats[r][c] || (heldSeats[r][c] && !sel[c]);
    }

    /**
     * Returns the column of a seat that becomes an isolated single seat in row r once
     * the seats flagged in sel are taken (it was not already isolated before), or -1.
     */
    private int findOrphanInRow(int r, boolean[] sel) {
        for (int c = 0; c < cols; c++) {
            if (occupiedAfter(r, c, sel)) {
                continue;
            }
            boolean leftAfter = (c == 0) || occupiedAfter(r, c - 1, sel);
            boolean rightAfter = (c == cols - 1) || occupiedAfter(r, c + 1, sel);
            if (!(leftAfter && rightAfter)) {
                continue;
            }
            boolean leftBefore = (c == 0) || occupiedBefore(r, c - 1, sel);
            boolean rightBefore = (c == cols - 1) || occupiedBefore(r, c + 1, sel);
            if (!(leftBefore && rightBefore)) {
                return c;
            }
        }
        return -1;
    }

    private boolean isRunAvailable(int r, int startCol, int n) {
        for (int c = startCol; c < startCol + n; c++) {
            if (bookedSeats[r][c] || heldSeats[r][c]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Finds every contiguous run of n available seats, sorts them by distance to the
     * auditorium centre and returns the best one that does not create an orphan seat
     * (falls back to the closest run overall). Returns null if no run exists.
     */
    public synchronized SeatCluster findBestCluster(int n) {
        if (n < 1 || n > cols) {
            return null;
        }
        ArrayList<SeatCluster> clusters = new ArrayList<SeatCluster>();
        double centerRow = rows / 2.0;
        double centerCol = cols / 2.0;
        for (int r = 0; r < rows; r++) {
            for (int start = 0; start + n <= cols; start++) {
                if (isRunAvailable(r, start, n)) {
                    double dr = (r + 0.5) - centerRow;
                    double dc = (start + n / 2.0) - centerCol;
                    double distance = Math.sqrt(dr * dr + dc * dc);
                    clusters.add(new SeatCluster(r, start, n, distance));
                }
            }
        }
        if (clusters.isEmpty()) {
            return null;
        }
        Collections.sort(clusters);
        Iterator<SeatCluster> it = clusters.iterator();
        while (it.hasNext()) {
            SeatCluster sc = it.next();
            boolean[] sel = new boolean[cols];
            for (int c = sc.getStartCol(); c < sc.getStartCol() + sc.getCount(); c++) {
                sel[c] = true;
            }
            if (findOrphanInRow(sc.getRow(), sel) < 0) {
                return sc;
            }
        }
        return clusters.get(0);
    }

    /**
     * Throws OrphanSeatException if taking the given seats would leave an isolated
     * single available seat (both neighbours occupied or a row edge) in any row.
     */
    public synchronized void validateNoOrphanSeats(ArrayList<Seat> selected)
            throws OrphanSeatException {
        if (selected == null || selected.isEmpty()) {
            return;
        }
        boolean[][] sel = new boolean[rows][cols];
        Iterator<Seat> it = selected.iterator();
        while (it.hasNext()) {
            Seat s = it.next();
            checkBounds(s.getRow(), s.getCol());
            sel[s.getRow()][s.getCol()] = true;
        }
        for (int r = 0; r < rows; r++) {
            boolean touched = false;
            for (int c = 0; c < cols; c++) {
                if (sel[r][c]) {
                    touched = true;
                }
            }
            if (!touched) {
                continue;
            }
            int orphan = findOrphanInRow(r, sel[r]);
            if (orphan >= 0) {
                throw new OrphanSeatException("Selecting these seats would leave seat "
                        + getSeatLabel(r, orphan) + " isolated. Please choose seats that "
                        + "do not leave a single empty seat.");
            }
        }
    }

    public String getSeatLabel(int r, int c) {
        StringBuffer sb = new StringBuffer();
        sb.append((char) ('A' + r));
        sb.append(c + 1);
        return sb.toString();
    }

    public String getShowId() {
        return showId;
    }

    public Movie getMovie() {
        return movie;
    }

    public void setMovie(Movie movie) {
        this.movie = movie;
    }

    public String getShowTime() {
        return showTime;
    }

    public void setShowTime(String showTime) {
        this.showTime = showTime;
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(double basePrice) {
        this.basePrice = basePrice;
    }

    @Override
    public String toString() {
        return showId + " - " + movie.getTitle() + " @ " + showTime;
    }
}
