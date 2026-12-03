package cinebook.service;

import cinebook.model.GroupSession;
import cinebook.model.Seat;
import cinebook.model.Show;

import java.util.Iterator;

public class GroupHoldThread extends Thread {
    public static final long GROUP_HOLD_DURATION_MS = 90000L;

    private final GroupSession session;
    private final long durationMs;

    public GroupHoldThread(GroupSession session) {
        this(session, GROUP_HOLD_DURATION_MS);
    }

    public GroupHoldThread(GroupSession session, long durationMs) {
        super("GroupHoldThread-" + session.getGroupCode());
        this.session = session;
        this.durationMs = durationMs;
        setDaemon(true);
    }

    @Override
    public void run() {
        try {
            Thread.sleep(durationMs);
        } catch (InterruptedException e) {
            // Session finished early (all seats paid) or was closed.
            return;
        }
        expire();
    }

    private void expire() {
        BookingManager manager = BookingManager.getInstance();
        Show show = session.getShow();
        // Same monitor as BookingManager's synchronized methods, so a payment and the
        // expiry can never interleave.
        synchronized (manager) {
            if (!session.isActive()) {
                return;
            }
            Iterator<Seat> it = session.getUnpaidSeats().iterator();
            while (it.hasNext()) {
                Seat s = it.next();
                if (show.isHeld(s.getRow(), s.getCol()) && !show.isBooked(s.getRow(), s.getCol())) {
                    show.releaseSeat(s.getRow(), s.getCol());
                }
            }
            session.setActive(false);
        }
        manager.notifyObservers(show.getShowId());
    }
}
