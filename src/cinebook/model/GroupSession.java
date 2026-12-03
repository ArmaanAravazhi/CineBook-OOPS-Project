package cinebook.model;

import java.util.ArrayList;
import java.util.Iterator;

public class GroupSession {
    private final String groupCode;
    private final Show show;
    private final ArrayList<Seat> groupSeats;
    private final ArrayList<String> paidSeatIds;
    private final String organizer;
    private boolean active;
    private Thread holdThread;

    public GroupSession(String groupCode, Show show, ArrayList<Seat> seats, String organizer) {
        this.groupCode = groupCode;
        this.show = show;
        this.organizer = organizer;
        this.groupSeats = new ArrayList<Seat>();
        Iterator<Seat> it = seats.iterator();
        while (it.hasNext()) {
            this.groupSeats.add(it.next().clone());
        }
        this.paidSeatIds = new ArrayList<String>();
        this.active = true;
        this.holdThread = null;
    }

    public String getGroupCode() {
        return groupCode;
    }

    public Show getShow() {
        return show;
    }

    public String getOrganizer() {
        return organizer;
    }

    public synchronized ArrayList<Seat> getGroupSeats() {
        return new ArrayList<Seat>(groupSeats);
    }

    public synchronized ArrayList<String> getPaidSeatIds() {
        return new ArrayList<String>(paidSeatIds);
    }

    public synchronized boolean isActive() {
        return active;
    }

    public synchronized void setActive(boolean active) {
        this.active = active;
    }

    public synchronized boolean isPaid(String seatId) {
        return paidSeatIds.contains(seatId);
    }

    public synchronized void markPaid(String seatId) {
        if (!paidSeatIds.contains(seatId)) {
            paidSeatIds.add(seatId);
        }
    }

    public synchronized boolean allPaid() {
        return paidSeatIds.size() >= groupSeats.size();
    }

    public synchronized ArrayList<Seat> getUnpaidSeats() {
        ArrayList<Seat> unpaid = new ArrayList<Seat>();
        Iterator<Seat> it = groupSeats.iterator();
        while (it.hasNext()) {
            Seat s = it.next();
            if (!paidSeatIds.contains(s.getSeatId())) {
                unpaid.add(s);
            }
        }
        return unpaid;
    }

    public synchronized Seat findSeat(int row, int col) {
        Iterator<Seat> it = groupSeats.iterator();
        while (it.hasNext()) {
            Seat s = it.next();
            if (s.getRow() == row && s.getCol() == col) {
                return s;
            }
        }
        return null;
    }

    public synchronized boolean hasUnpaidSeatAt(int row, int col) {
        Seat s = findSeat(row, col);
        return s != null && !paidSeatIds.contains(s.getSeatId());
    }

    public synchronized void setHoldThread(Thread holdThread) {
        this.holdThread = holdThread;
    }

    public synchronized void stopHoldThread() {
        if (holdThread != null) {
            holdThread.interrupt();
        }
    }

    @Override
    public String toString() {
        return groupCode + " [" + show.getShowId() + ", organizer=" + organizer
                + ", paid " + paidSeatIds.size() + "/" + groupSeats.size()
                + (active ? ", active]" : ", closed]");
    }
}
