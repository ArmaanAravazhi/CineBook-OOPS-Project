package cinebook.service;

import cinebook.exception.SeatAlreadyBookedException;
import cinebook.model.Booking;
import cinebook.model.Movie;
import cinebook.model.Seat;
import cinebook.model.SeatFactory;
import cinebook.model.Show;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.StringTokenizer;

public class FileHandler {
    public static final String MOVIES_FILE = "movies.txt";
    public static final String SHOWS_FILE = "shows.txt";
    public static final String BOOKINGS_FILE = "bookings.txt";
    public static final String DELIMITER = "|";
    public static final String EMPTY_MARK = "-";

    private FileHandler() {
    }

    public static boolean fileExists(String path) {
        File f = new File(path);
        return f.exists() && f.isFile();
    }

    // ---------------------------------------------------------------- Movies

    public static boolean saveMovies(ArrayList<Movie> movies) {
        BufferedWriter bw = null;
        try {
            bw = new BufferedWriter(new FileWriter(MOVIES_FILE));
            Iterator<Movie> it = movies.iterator();
            while (it.hasNext()) {
                Movie m = it.next();
                StringBuffer sb = new StringBuffer();
                sb.append(clean(m.getMovieId())).append(DELIMITER);
                sb.append(clean(m.getTitle())).append(DELIMITER);
                sb.append(clean(m.getGenre())).append(DELIMITER);
                sb.append(m.getDurationMins());
                bw.write(sb.toString());
                bw.newLine();
            }
            return true;
        } catch (IOException e) {
            System.err.println("Error saving " + MOVIES_FILE + ": " + e.getMessage());
            return false;
        } finally {
            closeQuietly(bw);
        }
    }

    public static ArrayList<Movie> loadMovies() {
        ArrayList<Movie> list = new ArrayList<Movie>();
        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader(MOVIES_FILE));
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0) {
                    continue;
                }
                StringTokenizer st = new StringTokenizer(line, DELIMITER);
                if (st.countTokens() < 4) {
                    continue;
                }
                try {
                    String id = st.nextToken();
                    String title = st.nextToken();
                    String genre = st.nextToken();
                    int duration = Integer.parseInt(st.nextToken().trim());
                    list.add(new Movie(id, title, genre, duration));
                } catch (NumberFormatException e) {
                    System.err.println("Skipping malformed movie line: " + line);
                }
            }
        } catch (FileNotFoundException e) {
            // No file yet: return empty list.
        } catch (IOException e) {
            System.err.println("Error reading " + MOVIES_FILE + ": " + e.getMessage());
        } finally {
            closeQuietly(br);
        }
        return list;
    }

    // ----------------------------------------------------------------- Shows

    public static boolean saveShows(ArrayList<Show> shows) {
        BufferedWriter bw = null;
        try {
            bw = new BufferedWriter(new FileWriter(SHOWS_FILE));
            Iterator<Show> it = shows.iterator();
            while (it.hasNext()) {
                Show s = it.next();
                StringBuffer sb = new StringBuffer();
                sb.append(clean(s.getShowId())).append(DELIMITER);
                sb.append(clean(s.getMovie().getMovieId())).append(DELIMITER);
                sb.append(clean(s.getShowTime())).append(DELIMITER);
                sb.append(s.getRows()).append(DELIMITER);
                sb.append(s.getCols()).append(DELIMITER);
                sb.append(s.getBasePrice()).append(DELIMITER);
                sb.append(encodeBookedSeats(s));
                bw.write(sb.toString());
                bw.newLine();
            }
            return true;
        } catch (IOException e) {
            System.err.println("Error saving " + SHOWS_FILE + ": " + e.getMessage());
            return false;
        } finally {
            closeQuietly(bw);
        }
    }

    public static ArrayList<Show> loadShows(ArrayList<Movie> movies) {
        ArrayList<Show> list = new ArrayList<Show>();
        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader(SHOWS_FILE));
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0) {
                    continue;
                }
                StringTokenizer st = new StringTokenizer(line, DELIMITER);
                if (st.countTokens() < 7) {
                    continue;
                }
                try {
                    String showId = st.nextToken();
                    String movieId = st.nextToken();
                    String showTime = st.nextToken();
                    int rows = Integer.parseInt(st.nextToken().trim());
                    int cols = Integer.parseInt(st.nextToken().trim());
                    double basePrice = Double.parseDouble(st.nextToken().trim());
                    String booked = st.nextToken().trim();

                    Movie movie = findMovieById(movies, movieId);
                    if (movie == null) {
                        continue;
                    }
                    Show show = new Show(showId, movie, showTime, rows, cols, basePrice);
                    applyBookedSeats(show, booked);
                    list.add(show);
                } catch (NumberFormatException e) {
                    System.err.println("Skipping malformed show line: " + line);
                }
            }
        } catch (FileNotFoundException e) {
            // No file yet: return empty list.
        } catch (IOException e) {
            System.err.println("Error reading " + SHOWS_FILE + ": " + e.getMessage());
        } finally {
            closeQuietly(br);
        }
        return list;
    }

    // -------------------------------------------------------------- Bookings

    public static boolean saveBookings(ArrayList<Booking> bookings) {
        BufferedWriter bw = null;
        try {
            bw = new BufferedWriter(new FileWriter(BOOKINGS_FILE));
            Iterator<Booking> it = bookings.iterator();
            while (it.hasNext()) {
                Booking b = it.next();
                StringBuffer sb = new StringBuffer();
                sb.append(clean(b.getBookingId())).append(DELIMITER);
                sb.append(clean(b.getUsername())).append(DELIMITER);
                sb.append(clean(b.getShow().getShowId())).append(DELIMITER);
                sb.append(clean(b.getStatus())).append(DELIMITER);
                sb.append(b.getDiscountAmount()).append(DELIMITER);
                sb.append(encodeSeats(b.getSeats()));
                bw.write(sb.toString());
                bw.newLine();
            }
            return true;
        } catch (IOException e) {
            System.err.println("Error saving " + BOOKINGS_FILE + ": " + e.getMessage());
            return false;
        } finally {
            closeQuietly(bw);
        }
    }

    public static ArrayList<Booking> loadBookings(ArrayList<Show> shows) {
        ArrayList<Booking> list = new ArrayList<Booking>();
        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader(BOOKINGS_FILE));
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0) {
                    continue;
                }
                StringTokenizer st = new StringTokenizer(line, DELIMITER);
                if (st.countTokens() < 6) {
                    continue;
                }
                try {
                    String bookingId = st.nextToken();
                    String username = st.nextToken();
                    String showId = st.nextToken();
                    String status = st.nextToken();
                    double discount = Double.parseDouble(st.nextToken().trim());
                    String seatSpec = st.nextToken().trim();

                    Show show = findShowById(shows, showId);
                    if (show == null) {
                        continue;
                    }
                    ArrayList<Seat> seats = decodeSeats(show, seatSpec);
                    Booking b = new Booking(bookingId, username, show, seats, discount);
                    b.setStatus(status);
                    list.add(b);
                } catch (NumberFormatException e) {
                    System.err.println("Skipping malformed booking line: " + line);
                }
            }
        } catch (FileNotFoundException e) {
            // No file yet: return empty list.
        } catch (IOException e) {
            System.err.println("Error reading " + BOOKINGS_FILE + ": " + e.getMessage());
        } finally {
            closeQuietly(br);
        }
        return list;
    }

    // ---------------------------------------------------------------- Ticket

    /**
     * Writes the booking receipt to ticket_&lt;id&gt;.txt.
     * Returns the file name on success, or null on failure.
     */
    public static String exportTicket(Booking b) {
        String fileName = "ticket_" + b.getBookingId() + ".txt";
        BufferedWriter bw = null;
        try {
            bw = new BufferedWriter(new FileWriter(fileName));
            bw.write(b.exportToText());
            return fileName;
        } catch (IOException e) {
            System.err.println("Error exporting ticket " + fileName + ": " + e.getMessage());
            return null;
        } finally {
            closeQuietly(bw);
        }
    }

    // --------------------------------------------------------------- Helpers

    private static String encodeBookedSeats(Show show) {
        StringBuffer sb = new StringBuffer();
        for (int r = 0; r < show.getRows(); r++) {
            for (int c = 0; c < show.getCols(); c++) {
                if (show.isBooked(r, c)) {
                    if (sb.length() > 0) {
                        sb.append(",");
                    }
                    sb.append(r).append(":").append(c);
                }
            }
        }
        return sb.length() == 0 ? EMPTY_MARK : sb.toString();
    }

    private static void applyBookedSeats(Show show, String encoded) {
        if (encoded == null || EMPTY_MARK.equals(encoded)) {
            return;
        }
        StringTokenizer pairs = new StringTokenizer(encoded, ",");
        while (pairs.hasMoreTokens()) {
            StringTokenizer pt = new StringTokenizer(pairs.nextToken(), ":");
            if (pt.countTokens() < 2) {
                continue;
            }
            try {
                int r = Integer.parseInt(pt.nextToken().trim());
                int c = Integer.parseInt(pt.nextToken().trim());
                if (r >= 0 && r < show.getRows() && c >= 0 && c < show.getCols()) {
                    show.confirmSeat(r, c);
                }
            } catch (NumberFormatException e) {
                System.err.println("Skipping malformed seat entry: " + encoded);
            } catch (SeatAlreadyBookedException e) {
                // Duplicate entry in file; seat is already marked booked.
            }
        }
    }

    private static String encodeSeats(ArrayList<Seat> seats) {
        StringBuffer sb = new StringBuffer();
        Iterator<Seat> it = seats.iterator();
        while (it.hasNext()) {
            Seat s = it.next();
            if (sb.length() > 0) {
                sb.append(",");
            }
            sb.append(s.getRow()).append(":").append(s.getCol());
        }
        return sb.length() == 0 ? EMPTY_MARK : sb.toString();
    }

    private static ArrayList<Seat> decodeSeats(Show show, String encoded) {
        ArrayList<Seat> seats = new ArrayList<Seat>();
        if (encoded == null || EMPTY_MARK.equals(encoded)) {
            return seats;
        }
        StringTokenizer pairs = new StringTokenizer(encoded, ",");
        while (pairs.hasMoreTokens()) {
            StringTokenizer pt = new StringTokenizer(pairs.nextToken(), ":");
            if (pt.countTokens() < 2) {
                continue;
            }
            try {
                int r = Integer.parseInt(pt.nextToken().trim());
                int c = Integer.parseInt(pt.nextToken().trim());
                if (r >= 0 && r < show.getRows() && c >= 0 && c < show.getCols()) {
                    seats.add(SeatFactory.createSeat(show.getSeatTypeForRow(r), r, c,
                            show.getBasePrice()));
                }
            } catch (NumberFormatException e) {
                System.err.println("Skipping malformed seat entry: " + encoded);
            }
        }
        return seats;
    }

    private static Movie findMovieById(ArrayList<Movie> movies, String movieId) {
        Iterator<Movie> it = movies.iterator();
        while (it.hasNext()) {
            Movie m = it.next();
            if (m.getMovieId().equals(movieId)) {
                return m;
            }
        }
        return null;
    }

    private static Show findShowById(ArrayList<Show> shows, String showId) {
        Iterator<Show> it = shows.iterator();
        while (it.hasNext()) {
            Show s = it.next();
            if (s.getShowId().equals(showId)) {
                return s;
            }
        }
        return null;
    }

    private static String clean(String value) {
        if (value == null) {
            return EMPTY_MARK;
        }
        String v = value.replace('|', '/').replace('\n', ' ').replace('\r', ' ').trim();
        return v.length() == 0 ? EMPTY_MARK : v;
    }

    private static void closeQuietly(Closeable c) {
        if (c != null) {
            try {
                c.close();
            } catch (IOException e) {
                System.err.println("Error closing stream: " + e.getMessage());
            }
        }
    }
}
