package cinebook.gui;

import cinebook.exception.InvalidCouponException;
import cinebook.exception.OrphanSeatException;
import cinebook.exception.SeatAlreadyBookedException;
import cinebook.exception.ShowNotFoundException;
import cinebook.model.Admin;
import cinebook.model.Booking;
import cinebook.model.Customer;
import cinebook.model.GroupSession;
import cinebook.model.Movie;
import cinebook.model.Seat;
import cinebook.model.SeatCluster;
import cinebook.model.Show;
import cinebook.model.User;
import cinebook.service.BookingManager;
import cinebook.service.DiscountStrategy;
import cinebook.service.FileHandler;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Iterator;

public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final BookingManager manager;
    private User currentUser;

    private final JPanel contentHolder;
    private final JLabel titleLabel;

    // Customer widgets
    private JTabbedPane customerTabs;
    private JComboBox<Movie> movieCombo;
    private JComboBox<Show> showCombo;
    private JScrollPane seatScroll;
    private SeatGridPanel seatGrid;
    private JTextField couponField;
    private JLabel bookStatusLabel;
    private DefaultListModel<Booking> bookingListModel;
    private JList<Booking> bookingList;
    private JTextArea bookingDetails;
    private boolean updatingCombos;
    private JSpinner seatCountSpinner;
    private final boolean secondary;

    public MainFrame() {
        this(false);
    }

    public MainFrame(boolean secondary) {
        super("CineBook");
        this.secondary = secondary;
        this.manager = BookingManager.getInstance();
        this.currentUser = null;
        this.updatingCombos = false;

        setSize(1000, 720);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeWindow();
            }
        });

        setLayout(new BorderLayout());

        titleLabel = new JLabel(" ");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 16f));

        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                performLogout();
            }
        });

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(titleLabel, BorderLayout.WEST);
        JButton secondWindowButton = new JButton("Open 2nd Window");
        secondWindowButton.setToolTipText("Log in as another user in a second window (live sync demo)");
        secondWindowButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openSecondWindow();
            }
        });
        JPanel headerButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerButtons.add(secondWindowButton);
        headerButtons.add(logoutButton);
        header.add(headerButtons, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        contentHolder = new JPanel(new BorderLayout());
        add(contentHolder, BorderLayout.CENTER);
    }

    // ------------------------------------------------------------- Lifecycle

    public void start() {
        if (!authenticateUser()) {
            if (secondary) {
                dispose();
                return;
            }
            System.exit(0);
        }
        setVisible(true);
    }

    private boolean authenticateUser() {
        LoginDialog dialog = new LoginDialog(this);
        dialog.setVisible(true);
        User user = dialog.getLoggedInUser();
        if (user == null) {
            return false;
        }
        currentUser = user;
        buildViewFor(user);
        return true;
    }

    private void performLogout() {
        disposeSeatGrid();
        contentHolder.removeAll();
        contentHolder.revalidate();
        contentHolder.repaint();
        currentUser = null;
        setVisible(false);
        if (!authenticateUser()) {
            if (secondary) {
                dispose();
                return;
            }
            System.exit(0);
        }
        setVisible(true);
    }

    private void closeWindow() {
        if (secondary) {
            disposeSeatGrid();
            dispose();
        } else {
            exitApplication();
        }
    }

    private void exitApplication() {
        disposeSeatGrid();
        dispose();
        System.exit(0);
    }

    /** Releases held seats and unregisters the grid from the observer list. */
    private void disposeSeatGrid() {
        if (seatGrid != null) {
            seatGrid.shutdown();
            seatGrid = null;
        }
    }

    /** Opens a second login + frame in the same JVM, tiled next to this window. */
    private void openSecondWindow() {
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int w = Math.max(640, screen.width / 2);
        int h = Math.min(760, screen.height - 60);
        setBounds(0, 0, w, h);
        MainFrame second = new MainFrame(true);
        second.setBounds(w, 0, w, h);
        second.start();
    }

    private void buildViewFor(User user) {
        contentHolder.removeAll();
        setTitle(user.getDashboardTitle());
        titleLabel.setText(user.getDashboardTitle());

        if (user instanceof Admin) {
            contentHolder.add(new AdminPanel(), BorderLayout.CENTER);
        } else if (user instanceof Customer) {
            contentHolder.add(buildCustomerView(), BorderLayout.CENTER);
        }
        contentHolder.revalidate();
        contentHolder.repaint();
    }

    // --------------------------------------------------------- Customer view

    private JTabbedPane buildCustomerView() {
        customerTabs = new JTabbedPane();
        customerTabs.addTab("Book Tickets", buildBookingTab());
        customerTabs.addTab("My Bookings", buildMyBookingsTab());
        customerTabs.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                onCustomerTabChanged();
            }
        });

        refreshMovieCombo();
        refreshBookingList();
        return customerTabs;
    }

    private void onCustomerTabChanged() {
        if (customerTabs.getSelectedIndex() == 1) {
            refreshBookingList();
        } else if (seatGrid != null) {
            seatGrid.refresh();
        }
    }

    // ---- Tab 1: Book Tickets

    private JPanel buildBookingTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        movieCombo = new JComboBox<Movie>();
        movieCombo.setPreferredSize(new Dimension(220, 28));
        showCombo = new JComboBox<Show>();
        showCombo.setPreferredSize(new Dimension(260, 28));

        movieCombo.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!updatingCombos) {
                    refreshShowCombo();
                }
            }
        });
        showCombo.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!updatingCombos) {
                    loadSeatGrid();
                }
            }
        });

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        top.add(new JLabel("Movie:"));
        top.add(movieCombo);
        top.add(new JLabel("Show:"));
        top.add(showCombo);

        seatCountSpinner = new JSpinner(new SpinnerNumberModel(2, 1, 12, 1));
        JButton bestButton = new JButton("Find Best Seats");
        JButton createGroupButton = new JButton("Create Group Split");
        JButton joinGroupButton = new JButton("Join Group Split");
        bestButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                findBestSeats();
            }
        });
        createGroupButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                createGroupSplit();
            }
        });
        joinGroupButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                joinGroupSplit();
            }
        });
        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        actionRow.add(new JLabel("Seats (N):"));
        actionRow.add(seatCountSpinner);
        actionRow.add(bestButton);
        actionRow.add(createGroupButton);
        actionRow.add(joinGroupButton);

        JPanel north = new JPanel(new GridLayout(2, 1, 0, 0));
        north.add(top);
        north.add(actionRow);
        panel.add(north, BorderLayout.NORTH);

        seatScroll = new JScrollPane();
        seatScroll.getVerticalScrollBar().setUnitIncrement(16);
        seatScroll.getHorizontalScrollBar().setUnitIncrement(16);
        panel.add(seatScroll, BorderLayout.CENTER);

        couponField = new JTextField(12);
        couponField.setToolTipText("Try SAVE10 or CINE20 (optional)");
        JButton bookButton = new JButton("Apply & Book");
        bookButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                bookSelectedSeats();
            }
        });

        JPanel couponRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        couponRow.add(new JLabel("Coupon code:"));
        couponRow.add(couponField);
        couponRow.add(bookButton);

        bookStatusLabel = new JLabel(" ");

        JPanel bottom = new JPanel(new GridLayout(2, 1, 0, 0));
        bottom.add(couponRow);
        bottom.add(bookStatusLabel);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshMovieCombo() {
        updatingCombos = true;
        Movie previous = (Movie) movieCombo.getSelectedItem();
        movieCombo.removeAllItems();
        ArrayList<Movie> movies = manager.getMoviesSorted();
        Iterator<Movie> it = movies.iterator();
        while (it.hasNext()) {
            movieCombo.addItem(it.next());
        }
        if (previous != null) {
            for (int i = 0; i < movieCombo.getItemCount(); i++) {
                if (movieCombo.getItemAt(i).getMovieId().equals(previous.getMovieId())) {
                    movieCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
        updatingCombos = false;
        refreshShowCombo();
    }

    private void refreshShowCombo() {
        updatingCombos = true;
        showCombo.removeAllItems();
        Movie movie = (Movie) movieCombo.getSelectedItem();
        if (movie != null) {
            Iterator<Show> it = manager.getShows().iterator();
            while (it.hasNext()) {
                Show s = it.next();
                if (s.getMovie().getMovieId().equals(movie.getMovieId())) {
                    showCombo.addItem(s);
                }
            }
        }
        updatingCombos = false;
        loadSeatGrid();
    }

    private void loadSeatGrid() {
        disposeSeatGrid();
        Show show = (Show) showCombo.getSelectedItem();
        if (show == null) {
            JLabel empty = new JLabel("No shows available for the selected movie.",
                    SwingConstants.CENTER);
            seatScroll.setViewportView(empty);
            return;
        }
        seatGrid = new SeatGridPanel(show);
        seatScroll.setViewportView(seatGrid);
        bookStatusLabel.setText(" ");
    }

    private void bookSelectedSeats() {
        if (seatGrid == null) {
            JOptionPane.showMessageDialog(this, "Please choose a movie and a show first.",
                    "No Show Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Show show = seatGrid.getShow();
        ArrayList<int[]> positions = seatGrid.getSelectedPositions();
        if (positions.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select at least one seat.",
                    "No Seats Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }

        DiscountStrategy strategy;
        try {
            strategy = manager.validateCoupon(couponField.getText());
        } catch (InvalidCouponException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid Coupon",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        Booking booking;
        try {
            booking = manager.createBooking(currentUser.getUsername(), show.getShowId(),
                    positions, strategy);
        } catch (ShowNotFoundException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Show Not Found",
                    JOptionPane.ERROR_MESSAGE);
            refreshMovieCombo();
            return;
        } catch (SeatAlreadyBookedException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Seat Unavailable",
                    JOptionPane.ERROR_MESSAGE);
            seatGrid.refresh();
            return;
        } catch (OrphanSeatException ex) {
            showOrphanWarning(ex);
            return;
        }

        seatGrid.clearSelectionAfterBooking();
        String ticketFile = FileHandler.exportTicket(booking);
        couponField.setText("");

        showBill(booking, strategy, ticketFile);

        bookStatusLabel.setText("Last booking: " + booking.getBookingId() + " (total "
                + String.format("%.2f", booking.calculateTotal()) + ")");
        refreshBookingList();
    }

    private void showBill(Booking booking, DiscountStrategy strategy, String ticketFile) {
        StringBuffer bill = new StringBuffer();
        bill.append(booking.exportToText());
        bill.append("Coupon     : ").append(strategy.toString()).append("\n");
        if (ticketFile != null) {
            bill.append("Ticket file: ").append(new File(ticketFile).getAbsolutePath())
                    .append("\n");
        } else {
            bill.append("Ticket file: export failed\n");
        }

        JTextArea area = new JTextArea(bill.toString());
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setEditable(false);
        area.setRows(24);
        area.setColumns(44);
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
                "Booking Confirmed - " + booking.getBookingId(),
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void showOrphanWarning(OrphanSeatException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Orphan Seat Warning",
                JOptionPane.WARNING_MESSAGE);
    }

    // ---- Smart cluster finder + group split

    private int readSeatCount() {
        try {
            seatCountSpinner.commitEdit();
        } catch (ParseException ex) {
            // keep the last valid value
        }
        return ((Number) seatCountSpinner.getValue()).intValue();
    }

    private void findBestSeats() {
        if (seatGrid == null) {
            JOptionPane.showMessageDialog(this, "Please choose a movie and a show first.",
                    "No Show Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int n = readSeatCount();
        SeatCluster best = seatGrid.findAndSelectBest(n);
        if (best == null) {
            JOptionPane.showMessageDialog(this, "No block of " + n
                    + " adjacent available seats was found in this show.",
                    "No Seats Found", JOptionPane.INFORMATION_MESSAGE);
        } else {
            bookStatusLabel.setText("Recommended: " + best);
        }
    }

    private void createGroupSplit() {
        if (seatGrid == null) {
            JOptionPane.showMessageDialog(this, "Please choose a movie and a show first.",
                    "No Show Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Show show = seatGrid.getShow();
        ArrayList<Seat> seats = seatGrid.getSelectedSeats();
        if (seats.size() < 2) {
            JOptionPane.showMessageDialog(this,
                    "Select at least 2 seats (or use Find Best Seats) to create a group split.",
                    "Not Enough Seats", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            show.validateNoOrphanSeats(seats);
        } catch (OrphanSeatException ex) {
            showOrphanWarning(ex);
            return;
        }

        // Hand the seats over: free our own 60s holds, the group session re-holds them for 90s.
        seatGrid.releaseAllHeld();
        try {
            GroupSession session = manager.createGroupSession(currentUser, show, seats);
            StringBuffer labels = new StringBuffer();
            Iterator<Seat> it = session.getGroupSeats().iterator();
            while (it.hasNext()) {
                if (labels.length() > 0) {
                    labels.append(", ");
                }
                labels.append(it.next().getSeatId());
            }
            JOptionPane.showMessageDialog(this,
                    "Group split created!\n\nGroup code: " + session.getGroupCode()
                            + "\nSeats (orange): " + labels
                            + "\nHeld for 90 seconds - only unpaid seats are released.\n\n"
                            + "Share the code: each friend uses \"Join Group Split\" and pays "
                            + "only their own seat.",
                    "Group Split " + session.getGroupCode(), JOptionPane.INFORMATION_MESSAGE);
            bookStatusLabel.setText("Group " + session.getGroupCode() + " created for "
                    + labels);
        } catch (SeatAlreadyBookedException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Seat Unavailable",
                    JOptionPane.ERROR_MESSAGE);
        } catch (OrphanSeatException ex) {
            showOrphanWarning(ex);
        }
        seatGrid.refresh();
    }

    private void joinGroupSplit() {
        String input = JOptionPane.showInputDialog(this,
                "Enter the group code (e.g. GRP-101):", "Join Group Split",
                JOptionPane.QUESTION_MESSAGE);
        if (input == null) {
            return;
        }
        GroupSession session = manager.findGroupSession(input);
        if (session == null || !session.isActive()) {
            JOptionPane.showMessageDialog(this, "Group \"" + input.trim()
                    + "\" was not found or has expired.", "Group Not Available",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        final ArrayList<Seat> unpaid = session.getUnpaidSeats();
        if (unpaid.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Every seat in this group is already paid.",
                    "Group Complete", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JComboBox<String> seatChoice = new JComboBox<String>();
        Iterator<Seat> it = unpaid.iterator();
        while (it.hasNext()) {
            Seat s = it.next();
            seatChoice.addItem(s.getSeatId() + " (" + s.getType() + ")  -  "
                    + String.format("%.2f", s.calculatePrice()));
        }
        JTextField myCoupon = new JTextField(couponField.getText(), 12);

        JPanel form = new JPanel(new GridLayout(0, 1, 4, 6));
        form.add(new JLabel("Group " + session.getGroupCode() + " - organizer "
                + session.getOrganizer()));
        form.add(new JLabel(session.getShow().toString()));
        form.add(new JLabel("Pick ONE orange seat to pay for:"));
        form.add(seatChoice);
        form.add(new JLabel("Your own coupon (optional):"));
        form.add(myCoupon);

        int choice = JOptionPane.showConfirmDialog(this, form, "Join Group Split - Pay Your Seat",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        DiscountStrategy strategy;
        try {
            strategy = manager.validateCoupon(myCoupon.getText());
        } catch (InvalidCouponException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid Coupon",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        Seat chosen = unpaid.get(seatChoice.getSelectedIndex());
        try {
            Booking booking = manager.payGroupSeat(currentUser, session.getGroupCode(),
                    chosen, strategy);
            String ticketName = "ticket_" + booking.getBookingId() + ".txt";
            String ticketFile = new File(ticketName).exists() ? ticketName : null;
            showBill(booking, strategy, ticketFile);
            bookStatusLabel.setText("Paid seat " + chosen.getSeatId() + " in group "
                    + session.getGroupCode() + " (total "
                    + String.format("%.2f", booking.calculateTotal()) + ")");
            refreshBookingList();
            if (seatGrid != null) {
                seatGrid.refresh();
            }
        } catch (ShowNotFoundException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Group Expired",
                    JOptionPane.WARNING_MESSAGE);
        } catch (SeatAlreadyBookedException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Seat Unavailable",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // ---- Tab 2: My Bookings

    private JPanel buildMyBookingsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        bookingListModel = new DefaultListModel<Booking>();
        bookingList = new JList<Booking>(bookingListModel);
        bookingList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookingList.addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting()) {
                    showSelectedBookingDetails();
                }
            }
        });
        JScrollPane listScroll = new JScrollPane(bookingList);
        listScroll.setBorder(BorderFactory.createTitledBorder("Booking History"));

        bookingDetails = new JTextArea();
        bookingDetails.setEditable(false);
        bookingDetails.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane detailScroll = new JScrollPane(bookingDetails);
        detailScroll.setBorder(BorderFactory.createTitledBorder("Details"));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listScroll, detailScroll);
        split.setDividerLocation(400);
        panel.add(split, BorderLayout.CENTER);

        JButton cancelButton = new JButton("Cancel Selected Booking");
        JButton exportButton = new JButton("Export Ticket");
        JButton refreshButton = new JButton("Refresh");

        cancelButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cancelSelectedBooking();
            }
        });
        exportButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                exportSelectedTicket();
            }
        });
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshBookingList();
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        buttons.add(cancelButton);
        buttons.add(exportButton);
        buttons.add(refreshButton);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshBookingList() {
        if (bookingListModel == null || currentUser == null) {
            return;
        }
        Booking previous = bookingList.getSelectedValue();
        bookingListModel.clear();
        ArrayList<Booking> mine = manager.getUserBookings(currentUser.getUsername());
        Iterator<Booking> it = mine.iterator();
        while (it.hasNext()) {
            bookingListModel.addElement(it.next());
        }
        if (previous != null) {
            for (int i = 0; i < bookingListModel.size(); i++) {
                if (bookingListModel.get(i).getBookingId().equals(previous.getBookingId())) {
                    bookingList.setSelectedIndex(i);
                    break;
                }
            }
        }
        showSelectedBookingDetails();
    }

    private void showSelectedBookingDetails() {
        Booking b = bookingList.getSelectedValue();
        if (b == null) {
            bookingDetails.setText("Select a booking to view its details.");
        } else {
            bookingDetails.setText(b.exportToText());
        }
        bookingDetails.setCaretPosition(0);
    }

    private void cancelSelectedBooking() {
        Booking b = bookingList.getSelectedValue();
        if (b == null) {
            JOptionPane.showMessageDialog(this, "Select a booking to cancel.",
                    "No Booking Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (Booking.CANCELLED.equals(b.getStatus())) {
            JOptionPane.showMessageDialog(this, "Booking " + b.getBookingId()
                    + " is already cancelled.", "Already Cancelled",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Cancel booking " + b.getBookingId() + "?\nRefund (80% of total): "
                        + String.format("%.2f", b.calculateRefund()),
                "Confirm Cancellation", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        double refund = manager.cancelBooking(b.getBookingId());
        if (refund < 0) {
            JOptionPane.showMessageDialog(this, "Booking could not be cancelled.",
                    "Cancellation Failed", JOptionPane.ERROR_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Booking " + b.getBookingId()
                    + " cancelled.\nRefund amount: " + String.format("%.2f", refund),
                    "Booking Cancelled", JOptionPane.INFORMATION_MESSAGE);
        }
        refreshBookingList();
        if (seatGrid != null) {
            seatGrid.refresh();
        }
    }

    private void exportSelectedTicket() {
        Booking b = bookingList.getSelectedValue();
        if (b == null) {
            JOptionPane.showMessageDialog(this, "Select a booking to export.",
                    "No Booking Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String fileName = FileHandler.exportTicket(b);
        if (fileName == null) {
            JOptionPane.showMessageDialog(this, "Ticket export failed.", "Export Error",
                    JOptionPane.ERROR_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Ticket saved to:\n"
                    + new File(fileName).getAbsolutePath(), "Ticket Exported",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }
}
