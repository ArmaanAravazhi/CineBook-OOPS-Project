package cinebook.service;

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
import cinebook.model.SeatFactory;
import cinebook.model.Show;
import cinebook.model.ShowObserver;
import cinebook.model.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;

public class BookingManager {
    public static final String COUPON_FLAT = "SAVE10";
    public static final String COUPON_PERCENT = "CINE20";
    public static final double FLAT_COUPON_VALUE = 10.0;
    public static final double PERCENT_COUPON_VALUE = 20.0;
    public static final String BOOKING_PREFIX = "BK";
    public static final String GROUP_PREFIX = "GRP-";

    private static BookingManager instance;

    private ArrayList<Movie> movies;
    private ArrayList<Show> shows;
    private ArrayList<Booking> bookings;
    private ArrayList<User> users;
    private ArrayList<GroupSession> groupSessions;
    private final ArrayList<ShowObserver> observers;
    private int nextBookingNo;
    private int nextGroupNo;

    private BookingManager() {
        movies = new ArrayList<Movie>();
        shows = new ArrayList<Show>();
        bookings = new ArrayList<Booking>();
        users = new ArrayList<User>();
        groupSessions = new ArrayList<GroupSession>();
        observers = new ArrayList<ShowObserver>();
        nextBookingNo = 1001;
        nextGroupNo = 101;

        users.add(new Admin("admin", "admin"));
        users.add(new Customer("user", "1234"));
        users.add(new Customer("user2", "1234"));

        if (FileHandler.fileExists(FileHandler.MOVIES_FILE)
                && FileHandler.fileExists(FileHandler.SHOWS_FILE)) {
            movies = FileHandler.loadMovies();
            shows = FileHandler.loadShows(movies);
            bookings = FileHandler.loadBookings(shows);
            relinkBookingsToCustomers();
            computeNextBookingNo();
        } else {
            seedSampleData();
            saveAll();
        }
    }

    public static synchronized BookingManager getInstance() {
        if (instance == null) {
            instance = new BookingManager();
        }
        return instance;
    }

    // ------------------------------------------------------------ Bootstrap

    private void seedSampleData() {
        Movie m1 = new Movie("M001", "Inception", "Sci-Fi", 148);
        Movie m2 = new Movie("M002", "The Dark Knight", "Action", 152);
        movies.add(m1);
        movies.add(m2);
        shows.add(new Show("S001", m1, "2026-12-01 18:00", 6, 8, 200.0));
        shows.add(new Show("S002", m2, "2026-12-01 21:00", 6, 8, 220.0));
    }

    private void relinkBookingsToCustomers() {
        Iterator<Booking> it = bookings.iterator();
        while (it.hasNext()) {
            Booking b = it.next();
            User u = findUser(b.getUsername());
            if (u instanceof Customer) {
                Customer c = (Customer) u;
                if (!c.getBookingIds().contains(b.getBookingId())) {
                    c.addBookingId(b.getBookingId());
                }
            }
        }
    }

    private void computeNextBookingNo() {
        int max = 1000;
        Iterator<Booking> it = bookings.iterator();
        while (it.hasNext()) {
            String id = it.next().getBookingId();
            if (id.startsWith(BOOKING_PREFIX)) {
                try {
                    int n = Integer.parseInt(id.substring(BOOKING_PREFIX.length()));
                    if (n > max) {
                        max = n;
                    }
                } catch (NumberFormatException e) {
                    // Ignore IDs that do not follow the numeric pattern.
                }
            }
        }
        nextBookingNo = max + 1;
    }

    private String generateBookingId() {
        String id = BOOKING_PREFIX + nextBookingNo;
        nextBookingNo++;
        return id;
    }

    private void saveAll() {
        FileHandler.saveMovies(movies);
        FileHandler.saveShows(shows);
        FileHandler.saveBookings(bookings);
    }

    // ----------------------------------------------------------------- Users

    public synchronized User authenticate(String username, String password) {
        Iterator<User> it = users.iterator();
        while (it.hasNext()) {
            User u = it.next();
            if (u.authenticate(username, password)) {
                return u;
            }
        }
        return null;
    }

    private User findUser(String username) {
        Iterator<User> it = users.iterator();
        while (it.hasNext()) {
            User u = it.next();
            if (u.getUsername().equals(username)) {
                return u;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- Movies

    public synchronized void addMovie(Movie movie) {
        movies.add(movie);
        FileHandler.saveMovies(movies);
    }

    public synchronized boolean removeMovie(String movieId) {
        boolean removed = false;
        Iterator<Movie> mit = movies.iterator();
        while (mit.hasNext()) {
            if (mit.next().getMovieId().equals(movieId)) {
                mit.remove();
                removed = true;
                break;
            }
        }
        if (!removed) {
            return false;
        }
        Iterator<Show> sit = shows.iterator();
        while (sit.hasNext()) {
            Show s = sit.next();
            if (s.getMovie().getMovieId().equals(movieId)) {
                cancelBookingsForShow(s);
                sit.remove();
                notifyObservers(s.getShowId());
            }
        }
        saveAll();
        return true;
    }

    public synchronized Movie findMovie(String movieId) {
        Iterator<Movie> it = movies.iterator();
        while (it.hasNext()) {
            Movie m = it.next();
            if (m.getMovieId().equals(movieId)) {
                return m;
            }
        }
        return null;
    }

    public synchronized ArrayList<Movie> getMoviesSorted() {
        ArrayList<Movie> copy = new ArrayList<Movie>(movies);
        Collections.sort(copy);
        return copy;
    }

    // ----------------------------------------------------------------- Shows

    public synchronized void addShow(Show show) {
        shows.add(show);
        FileHandler.saveShows(shows);
    }

    public synchronized void removeShow(String showId) throws ShowNotFoundException {
        Show show = findShow(showId);
        cancelBookingsForShow(show);
        shows.remove(show);
        FileHandler.saveShows(shows);
        FileHandler.saveBookings(bookings);
        notifyObservers(showId);
    }

    public synchronized Show findShow(String showId) throws ShowNotFoundException {
        Iterator<Show> it = shows.iterator();
        while (it.hasNext()) {
            Show s = it.next();
            if (s.getShowId().equals(showId)) {
                return s;
            }
        }
        throw new ShowNotFoundException("No show found with ID: " + showId);
    }

    private void cancelBookingsForShow(Show show) {
        closeGroupSessionsForShow(show);
        Iterator<Booking> it = bookings.iterator();
        while (it.hasNext()) {
            Booking b = it.next();
            if (b.getShow() == show && Booking.CONFIRMED.equals(b.getStatus())) {
                b.cancel();
            }
        }
    }

    // --------------------------------------------------------------- Coupons

    public DiscountStrategy validateCoupon(String code) throws InvalidCouponException {
        if (code == null || code.trim().length() == 0) {
            return new NoDiscount();
        }
        String c = code.trim();
        if (c.equalsIgnoreCase(COUPON_FLAT)) {
            return new FlatDiscount(FLAT_COUPON_VALUE);
        } else if (c.equalsIgnoreCase(COUPON_PERCENT)) {
            return new PercentDiscount(PERCENT_COUPON_VALUE);
        }
        throw new InvalidCouponException("Invalid coupon code: " + c);
    }

    // ------------------------------------------------------------- Seat hold

    /**
     * Temporarily holds the given seats (60s) and returns the running hold thread.
     * Interrupt the returned thread to cancel the automatic release.
     */
    public SeatHoldThread holdSeats(String showId, ArrayList<int[]> positions)
            throws ShowNotFoundException, SeatAlreadyBookedException {
        Show show = findShow(showId);
        ArrayList<int[]> held = new ArrayList<int[]>();
        Iterator<int[]> it = positions.iterator();
        while (it.hasNext()) {
            int[] p = it.next();
            if (show.holdSeat(p[0], p[1])) {
                held.add(p);
            } else {
                Iterator<int[]> rb = held.iterator();
                while (rb.hasNext()) {
                    int[] q = rb.next();
                    show.releaseSeat(q[0], q[1]);
                }
                throw new SeatAlreadyBookedException("Seat " + show.getSeatLabel(p[0], p[1])
                        + " is not available.");
            }
        }
        SeatHoldThread thread = new SeatHoldThread(show, held);
        thread.start();
        return thread;
    }

    public void releaseSeats(String showId, ArrayList<int[]> positions)
            throws ShowNotFoundException {
        Show show = findShow(showId);
        Iterator<int[]> it = positions.iterator();
        while (it.hasNext()) {
            int[] p = it.next();
            show.releaseSeat(p[0], p[1]);
        }
    }

    // -------------------------------------------------------------- Bookings

    public synchronized Booking createBooking(String username, String showId,
                                              ArrayList<int[]> positions,
                                              DiscountStrategy discount)
            throws ShowNotFoundException, SeatAlreadyBookedException, OrphanSeatException {
        if (positions == null || positions.isEmpty()) {
            throw new IllegalArgumentException("At least one seat must be selected");
        }
        Show show = findShow(showId);
        ArrayList<int[]> confirmed = new ArrayList<int[]>();
        ArrayList<Seat> seats = new ArrayList<Seat>();
        Iterator<int[]> pit = positions.iterator();
        while (pit.hasNext()) {
            int[] p = pit.next();
            seats.add(SeatFactory.createSeat(show.getSeatTypeForRow(p[0]),
                    p[0], p[1], show.getBasePrice()));
        }
        show.validateNoOrphanSeats(seats);

        try {
            Iterator<int[]> it = positions.iterator();
            while (it.hasNext()) {
                int[] p = it.next();
                show.confirmSeat(p[0], p[1]);
                confirmed.add(p);
            }
        } catch (SeatAlreadyBookedException e) {
            Iterator<int[]> rb = confirmed.iterator();
            while (rb.hasNext()) {
                int[] q = rb.next();
                show.freeBookedSeat(q[0], q[1]);
            }
            throw e;
        }

        double subtotal = 0;
        Iterator<Seat> sit = seats.iterator();
        while (sit.hasNext()) {
            subtotal += sit.next().calculatePrice();
        }
        DiscountStrategy strategy = (discount == null) ? new NoDiscount() : discount;
        double discountAmount = strategy.applyDiscount(subtotal);

        Booking booking = new Booking(generateBookingId(), username, show, seats, discountAmount);
        bookings.add(booking);

        User u = findUser(username);
        if (u instanceof Customer) {
            ((Customer) u).addBookingId(booking.getBookingId());
        }

        FileHandler.saveShows(shows);
        FileHandler.saveBookings(bookings);
        notifyObservers(show.getShowId());
        return booking;
    }

    /**
     * Cancels a booking and returns the refund amount,
     * or -1.0 if the booking does not exist or is already cancelled.
     */
    public synchronized double cancelBooking(String bookingId) {
        Booking b = findBooking(bookingId);
        if (b == null || Booking.CANCELLED.equals(b.getStatus())) {
            return -1.0;
        }
        double refund = b.calculateRefund();
        b.cancel();
        FileHandler.saveShows(shows);
        FileHandler.saveBookings(bookings);
        notifyObservers(b.getShow().getShowId());
        return refund;
    }

    public synchronized Booking findBooking(String bookingId) {
        Iterator<Booking> it = bookings.iterator();
        while (it.hasNext()) {
            Booking b = it.next();
            if (b.getBookingId().equals(bookingId)) {
                return b;
            }
        }
        return null;
    }

    public synchronized ArrayList<Booking> getUserBookings(String username) {
        ArrayList<Booking> result = new ArrayList<Booking>();
        Iterator<Booking> it = bookings.iterator();
        while (it.hasNext()) {
            Booking b = it.next();
            if (b.getUsername().equals(username)) {
                result.add(b);
            }
        }
        return result;
    }

    // -------------------------------------------------------------- Observers

    public void addObserver(ShowObserver observer) {
        synchronized (observers) {
            if (observer != null && !observers.contains(observer)) {
                observers.add(observer);
            }
        }
    }

    public void removeObserver(ShowObserver observer) {
        synchronized (observers) {
            observers.remove(observer);
        }
    }

    public void notifyObservers(String showId) {
        ArrayList<ShowObserver> snapshot;
        synchronized (observers) {
            snapshot = new ArrayList<ShowObserver>(observers);
        }
        Iterator<ShowObserver> it = snapshot.iterator();
        while (it.hasNext()) {
            it.next().onShowUpdated(showId);
        }
    }

    // ---------------------------------------------------------- Group splits

    /**
     * Holds the given seats for the group (90s) and returns the new session.
     * The organizer and the friends then pay one seat each via payGroupSeat().
     */
    public synchronized GroupSession createGroupSession(User organizer, Show show,
                                                        ArrayList<Seat> seats)
            throws SeatAlreadyBookedException, OrphanSeatException {
        if (organizer == null || show == null || seats == null || seats.size() < 2) {
            throw new IllegalArgumentException(
                    "A group split needs an organizer, a show and at least 2 seats");
        }
        show.validateNoOrphanSeats(seats);

        ArrayList<Seat> held = new ArrayList<Seat>();
        Iterator<Seat> it = seats.iterator();
        while (it.hasNext()) {
            Seat s = it.next();
            if (show.holdSeat(s.getRow(), s.getCol())) {
                held.add(s);
            } else {
                Iterator<Seat> rb = held.iterator();
                while (rb.hasNext()) {
                    Seat q = rb.next();
                    show.releaseSeat(q.getRow(), q.getCol());
                }
                throw new SeatAlreadyBookedException("Seat "
                        + show.getSeatLabel(s.getRow(), s.getCol())
                        + " is no longer available.");
            }
        }

        String code = GROUP_PREFIX + nextGroupNo;
        nextGroupNo++;
        GroupSession session = new GroupSession(code, show, held, organizer.getUsername());
        GroupHoldThread thread = new GroupHoldThread(session);
        session.setHoldThread(thread);
        groupSessions.add(session);
        thread.start();
        notifyObservers(show.getShowId());
        return session;
    }

    public synchronized GroupSession findGroupSession(String code) {
        if (code == null) {
            return null;
        }
        String wanted = code.trim();
        Iterator<GroupSession> it = groupSessions.iterator();
        while (it.hasNext()) {
            GroupSession g = it.next();
            if (g.getGroupCode().equalsIgnoreCase(wanted)) {
                return g;
            }
        }
        return null;
    }

    /** Returns the active session that still holds (unpaid) the given seat, or null. */
    public synchronized GroupSession findActiveGroupSessionForSeat(Show show, int r, int c) {
        Iterator<GroupSession> it = groupSessions.iterator();
        while (it.hasNext()) {
            GroupSession g = it.next();
            if (g.getShow() == show && g.isActive() && g.hasUnpaidSeatAt(r, c)) {
                return g;
            }
        }
        return null;
    }

    /**
     * Pays for ONE seat of a group session: confirms that seat, creates the payer's own
     * Booking (with their own discount), exports the ticket and notifies observers.
     */
    public synchronized Booking payGroupSeat(User user, String code, Seat seat,
                                             DiscountStrategy discount)
            throws ShowNotFoundException, SeatAlreadyBookedException {
        GroupSession session = findGroupSession(code);
        if (session == null || !session.isActive()) {
            throw new ShowNotFoundException("Group session " + code
                    + " was not found or has expired.");
        }
        Show show = session.getShow();
        Seat target = session.findSeat(seat.getRow(), seat.getCol());
        if (target == null) {
            throw new SeatAlreadyBookedException("Seat "
                    + show.getSeatLabel(seat.getRow(), seat.getCol())
                    + " does not belong to group " + session.getGroupCode() + ".");
        }
        if (session.isPaid(target.getSeatId())) {
            throw new SeatAlreadyBookedException("Seat " + target.getSeatId()
                    + " has already been paid for.");
        }

        show.confirmSeat(target.getRow(), target.getCol());

        ArrayList<Seat> mine = new ArrayList<Seat>();
        mine.add(target);
        DiscountStrategy strategy = (discount == null) ? new NoDiscount() : discount;
        double discountAmount = strategy.applyDiscount(target.calculatePrice());

        Booking booking = new Booking(generateBookingId(), user.getUsername(), show, mine,
                discountAmount);
        bookings.add(booking);
        if (user instanceof Customer) {
            ((Customer) user).addBookingId(booking.getBookingId());
        }

        session.markPaid(target.getSeatId());
        if (session.allPaid()) {
            session.setActive(false);
            session.stopHoldThread();
        }

        FileHandler.saveShows(shows);
        FileHandler.saveBookings(bookings);
        FileHandler.exportTicket(booking);
        notifyObservers(show.getShowId());
        return booking;
    }

    private void closeGroupSessionsForShow(Show show) {
        Iterator<GroupSession> it = groupSessions.iterator();
        while (it.hasNext()) {
            GroupSession g = it.next();
            if (g.getShow() == show) {
                g.setActive(false);
                g.stopHoldThread();
            }
        }
    }

    // --------------------------------------------------------------- Getters

    public synchronized ArrayList<Movie> getMovies() {
        return movies;
    }

    public synchronized ArrayList<Show> getShows() {
        return shows;
    }

    public synchronized ArrayList<Booking> getBookings() {
        return bookings;
    }

    public synchronized ArrayList<User> getUsers() {
        return users;
    }
}
