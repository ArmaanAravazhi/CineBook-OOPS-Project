package cinebook.gui;

import cinebook.model.GroupSession;
import cinebook.model.Seat;
import cinebook.model.SeatCluster;
import cinebook.model.SeatFactory;
import cinebook.model.Show;
import cinebook.model.ShowObserver;
import cinebook.service.BookingManager;
import cinebook.service.SeatHoldThread;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

public class SeatGridPanel extends JPanel implements ShowObserver {
    private static final long serialVersionUID = 1L;

    public static final Color COLOR_AVAILABLE = new Color(76, 175, 80);
    public static final Color COLOR_SELECTED = new Color(255, 235, 59);
    public static final Color COLOR_RECOMMENDED = new Color(0, 229, 255);
    public static final Color COLOR_GROUP = new Color(255, 152, 0);
    public static final Color COLOR_BOOKED = new Color(229, 57, 53);
    public static final Color COLOR_HELD_OTHER = Color.LIGHT_GRAY;

    private final Show show;
    private final BookingManager manager;
    private final JButton[][] buttons;
    private final boolean[][] selected;
    private final boolean[][] recommended;
    private final SeatHoldThread[][] holdThreads;
    private final JLabel priceLabel;
    private final JLabel statusLabel;

    public SeatGridPanel(Show show) {
        super(new BorderLayout(8, 8));
        this.show = show;
        this.manager = BookingManager.getInstance();
        this.buttons = new JButton[show.getRows()][show.getCols()];
        this.selected = new boolean[show.getRows()][show.getCols()];
        this.recommended = new boolean[show.getRows()][show.getCols()];
        this.holdThreads = new SeatHoldThread[show.getRows()][show.getCols()];
        this.priceLabel = new JLabel("", SwingConstants.CENTER);
        this.statusLabel = new JLabel(" ", SwingConstants.CENTER);

        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel screen = new JLabel("SCREEN", SwingConstants.CENTER);
        screen.setOpaque(true);
        screen.setBackground(Color.DARK_GRAY);
        screen.setForeground(Color.WHITE);
        screen.setPreferredSize(new Dimension(100, 28));

        priceLabel.setFont(priceLabel.getFont().deriveFont(Font.BOLD, 14f));

        add(screen, BorderLayout.NORTH);
        add(buildGrid(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        manager.addObserver(this);
        refresh();
    }

    // ------------------------------------------------------- Observer hook

    @Override
    public void onShowUpdated(String showId) {
        if (!show.getShowId().equals(showId)) {
            return;
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                refresh();
            }
        });
    }

    // ---------------------------------------------------------- UI building

    private JPanel buildGrid() {
        JPanel grid = new JPanel(new GridLayout(show.getRows(), show.getCols() + 1, 5, 5));
        for (int r = 0; r < show.getRows(); r++) {
            JLabel rowLabel = new JLabel(String.valueOf((char) ('A' + r)), SwingConstants.CENTER);
            rowLabel.setFont(rowLabel.getFont().deriveFont(Font.BOLD));
            grid.add(rowLabel);
            for (int c = 0; c < show.getCols(); c++) {
                JButton b = createSeatButton(r, c);
                buttons[r][c] = b;
                grid.add(b);
            }
        }
        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        wrapper.add(grid);
        return wrapper;
    }

    private JButton createSeatButton(int r, int c) {
        final int fr = r;
        final int fc = c;
        String type = show.getSeatTypeForRow(r);

        JButton b = new JButton(show.getSeatLabel(r, c));
        b.setPreferredSize(new Dimension(54, 36));
        b.setMargin(new Insets(0, 0, 0, 0));
        b.setFont(b.getFont().deriveFont(Font.BOLD, 11f));
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setForeground(Color.BLACK);
        b.setBorder(BorderFactory.createLineBorder(borderColorFor(type), 3));
        b.setToolTipText(defaultTip(r, c));
        b.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleSeat(fr, fc);
            }
        });
        return b;
    }

    private String defaultTip(int r, int c) {
        String type = show.getSeatTypeForRow(r);
        return type + " - " + String.format("%.2f", priceOf(r, c));
    }

    private Color borderColorFor(String type) {
        if (Seat.REGULAR.equals(type)) {
            return Color.GRAY;
        } else if (Seat.PREMIUM.equals(type)) {
            return new Color(30, 90, 200);
        }
        return new Color(170, 0, 170);
    }

    private JPanel buildFooter() {
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 2));
        legend.add(createLegendLabel("Available", COLOR_AVAILABLE));
        legend.add(createLegendLabel("Selected", COLOR_SELECTED));
        legend.add(createLegendLabel("Recommended", COLOR_RECOMMENDED));
        legend.add(createLegendLabel("Group Held", COLOR_GROUP));
        legend.add(createLegendLabel("Booked", COLOR_BOOKED));

        JPanel types = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        types.add(createBorderLegend("Regular (rows A-B)", borderColorFor(Seat.REGULAR)));
        types.add(createBorderLegend("Premium (rows C-D)", borderColorFor(Seat.PREMIUM)));
        types.add(createBorderLegend("Recliner (row E+)", borderColorFor(Seat.RECLINER)));

        JPanel footer = new JPanel(new GridLayout(4, 1, 2, 2));
        footer.add(legend);
        footer.add(types);
        footer.add(priceLabel);
        footer.add(statusLabel);
        return footer;
    }

    private JLabel createLegendLabel(String text, Color color) {
        JLabel l = new JLabel(" " + text + " ", SwingConstants.CENTER);
        l.setOpaque(true);
        l.setBackground(color);
        l.setForeground(Color.BLACK);
        l.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY));
        return l;
    }

    private JLabel createBorderLegend(String text, Color border) {
        JLabel l = new JLabel(" " + text + " ", SwingConstants.CENTER);
        l.setBorder(BorderFactory.createLineBorder(border, 2));
        return l;
    }

    // ------------------------------------------------------ Seat selection

    private void toggleSeat(int r, int c) {
        assert r >= 0 && r < show.getRows() && c >= 0 && c < show.getCols()
                : "Seat out of bounds: (" + r + "," + c + ")";
        if (selected[r][c]) {
            deselect(r, c);
            statusLabel.setText("Seat " + show.getSeatLabel(r, c) + " released.");
        } else {
            if (!show.holdSeat(r, c)) {
                statusLabel.setText("Seat " + show.getSeatLabel(r, c) + " is not available.");
                refresh();
                return;
            }
            selected[r][c] = true;
            recommended[r][c] = false;
            startHoldThread(r, c);
            statusLabel.setText("Seat " + show.getSeatLabel(r, c)
                    + " held for 60 seconds. Confirm your booking before it expires.");
        }
        refresh();
        manager.notifyObservers(show.getShowId());
    }

    private void startHoldThread(int r, int c) {
        final int fr = r;
        final int fc = c;
        ArrayList<int[]> one = new ArrayList<int[]>();
        one.add(new int[] { r, c });

        SeatHoldThread thread = new SeatHoldThread(show, one) {
            @Override
            public void run() {
                super.run();
                final SeatHoldThread self = this;
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        handleHoldExpired(fr, fc, self);
                    }
                });
            }
        };
        holdThreads[r][c] = thread;
        thread.start();
    }

    private void handleHoldExpired(int r, int c, SeatHoldThread source) {
        if (holdThreads[r][c] != source) {
            return; // hold was cancelled, replaced or converted into a booking
        }
        holdThreads[r][c] = null;
        if (selected[r][c] && !show.isBooked(r, c)) {
            selected[r][c] = false;
            recommended[r][c] = false;
            statusLabel.setText("Hold expired for seat " + show.getSeatLabel(r, c) + ".");
        }
        refresh();
        manager.notifyObservers(show.getShowId());
    }

    private void cancelThread(int r, int c) {
        SeatHoldThread t = holdThreads[r][c];
        if (t != null) {
            holdThreads[r][c] = null;
            t.interrupt();
        }
    }

    private void deselect(int r, int c) {
        selected[r][c] = false;
        recommended[r][c] = false;
        cancelThread(r, c);
        show.releaseSeat(r, c);
    }

    // ------------------------------------------------------------ Public API

    public Show getShow() {
        return show;
    }

    public ArrayList<int[]> getSelectedPositions() {
        ArrayList<int[]> list = new ArrayList<int[]>();
        for (int r = 0; r < show.getRows(); r++) {
            for (int c = 0; c < show.getCols(); c++) {
                if (selected[r][c] && show.isHeld(r, c)) {
                    list.add(new int[] { r, c });
                }
            }
        }
        return list;
    }

    public ArrayList<Seat> getSelectedSeats() {
        ArrayList<Seat> list = new ArrayList<Seat>();
        for (int r = 0; r < show.getRows(); r++) {
            for (int c = 0; c < show.getCols(); c++) {
                if (selected[r][c] && show.isHeld(r, c)) {
                    list.add(SeatFactory.createSeat(show.getSeatTypeForRow(r), r, c,
                            show.getBasePrice()));
                }
            }
        }
        return list;
    }

    public double getSubtotal() {
        double total = 0;
        for (int r = 0; r < show.getRows(); r++) {
            for (int c = 0; c < show.getCols(); c++) {
                if (selected[r][c]) {
                    total += priceOf(r, c);
                }
            }
        }
        return total;
    }

    private double priceOf(int r, int c) {
        Seat s = SeatFactory.createSeat(show.getSeatTypeForRow(r), r, c, show.getBasePrice());
        return s.calculatePrice();
    }

    /**
     * Smart cluster finder: drops the current selection, asks the Show for the best
     * contiguous block of n seats, holds it, selects it and highlights it in CYAN.
     * Returns the cluster, or null when no block of n seats is free.
     */
    public SeatCluster findAndSelectBest(int n) {
        releaseAllHeld();
        SeatCluster best = show.findBestCluster(n);
        if (best == null) {
            statusLabel.setText("No block of " + n + " adjacent seats is available.");
            return null;
        }
        ArrayList<int[]> got = new ArrayList<int[]>();
        boolean ok = true;
        for (int c = best.getStartCol(); c < best.getStartCol() + best.getCount(); c++) {
            if (show.holdSeat(best.getRow(), c)) {
                got.add(new int[] { best.getRow(), c });
            } else {
                ok = false;
                break;
            }
        }
        if (!ok) {
            for (int i = 0; i < got.size(); i++) {
                int[] p = got.get(i);
                show.releaseSeat(p[0], p[1]);
            }
            statusLabel.setText("Those seats were just taken. Please try again.");
            refresh();
            manager.notifyObservers(show.getShowId());
            return null;
        }
        for (int i = 0; i < got.size(); i++) {
            int[] p = got.get(i);
            selected[p[0]][p[1]] = true;
            recommended[p[0]][p[1]] = true;
            startHoldThread(p[0], p[1]);
        }
        statusLabel.setText("Best seats: " + best + ". Held for 60 seconds.");
        refresh();
        manager.notifyObservers(show.getShowId());
        return best;
    }

    /** Releases every seat currently held by this panel (used when leaving the screen). */
    public void releaseAllHeld() {
        boolean any = false;
        for (int r = 0; r < show.getRows(); r++) {
            for (int c = 0; c < show.getCols(); c++) {
                if (selected[r][c]) {
                    deselect(r, c);
                    any = true;
                }
            }
        }
        refresh();
        if (any) {
            manager.notifyObservers(show.getShowId());
        }
    }

    /** Releases held seats and stops listening for show updates (window/panel closed). */
    public void shutdown() {
        manager.removeObserver(this);
        releaseAllHeld();
    }

    /** Clears the selection after the held seats have been converted into a booking. */
    public void clearSelectionAfterBooking() {
        for (int r = 0; r < show.getRows(); r++) {
            for (int c = 0; c < show.getCols(); c++) {
                if (selected[r][c]) {
                    selected[r][c] = false;
                    recommended[r][c] = false;
                    cancelThread(r, c);
                }
            }
        }
        statusLabel.setText("Booking confirmed.");
        refresh();
    }

    public void refresh() {
        int count = 0;
        double total = 0;
        for (int r = 0; r < show.getRows(); r++) {
            for (int c = 0; c < show.getCols(); c++) {
                JButton b = buttons[r][c];
                boolean booked = show.isBooked(r, c);
                boolean held = show.isHeld(r, c);

                if (selected[r][c] && (booked || !held)) {
                    selected[r][c] = false;
                    recommended[r][c] = false;
                    cancelThread(r, c);
                    if (!booked) {
                        statusLabel.setText("Seat " + show.getSeatLabel(r, c)
                                + " is no longer held.");
                    }
                }

                String tip = defaultTip(r, c);
                if (booked) {
                    b.setBackground(COLOR_BOOKED);
                    b.setEnabled(false);
                } else if (selected[r][c]) {
                    b.setBackground(recommended[r][c] ? COLOR_RECOMMENDED : COLOR_SELECTED);
                    b.setEnabled(true);
                    count++;
                    total += priceOf(r, c);
                } else if (held) {
                    GroupSession g = manager.findActiveGroupSessionForSeat(show, r, c);
                    if (g != null) {
                        b.setBackground(COLOR_GROUP);
                        tip = "Group " + g.getGroupCode() + " (organizer " + g.getOrganizer()
                                + ") - unpaid";
                    } else {
                        b.setBackground(COLOR_HELD_OTHER);
                    }
                    b.setEnabled(false);
                } else {
                    b.setBackground(COLOR_AVAILABLE);
                    b.setEnabled(true);
                }
                b.setToolTipText(tip);
            }
        }
        priceLabel.setText("Selected seats: " + count + "   |   Subtotal: "
                + String.format("%.2f", total));
        repaint();
    }
}
