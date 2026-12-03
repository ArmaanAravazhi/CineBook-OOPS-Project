package cinebook.service;

import cinebook.model.Show;

import java.util.ArrayList;
import java.util.Iterator;

public class SeatHoldThread extends Thread {
    public static final long HOLD_DURATION_MS = 60000L;

    private final Show show;
    private final ArrayList<int[]> positions;
    private final long durationMs;

    public SeatHoldThread(Show show, ArrayList<int[]> positions) {
        this(show, positions, HOLD_DURATION_MS);
    }

    public SeatHoldThread(Show show, ArrayList<int[]> positions, long durationMs) {
        super("SeatHoldThread-" + show.getShowId());
        this.show = show;
        this.positions = new ArrayList<int[]>(positions);
        this.durationMs = durationMs;
        setDaemon(true);
    }

    @Override
    public void run() {
        try {
            Thread.sleep(durationMs);
        } catch (InterruptedException e) {
            // Hold cancelled by the caller (booking confirmed or manually released).
            return;
        }
        releaseUnconfirmedSeats();
    }

    private void releaseUnconfirmedSeats() {
        synchronized (show) {
            Iterator<int[]> it = positions.iterator();
            while (it.hasNext()) {
                int[] p = it.next();
                if (show.isHeld(p[0], p[1]) && !show.isBooked(p[0], p[1])) {
                    show.releaseSeat(p[0], p[1]);
                }
            }
        }
    }
}
