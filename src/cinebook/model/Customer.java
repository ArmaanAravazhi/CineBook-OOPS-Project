package cinebook.model;

import java.util.ArrayList;

public class Customer extends User {
    public static final String ROLE = "CUSTOMER";

    private ArrayList<String> bookingIds;

    public Customer(String username, String password) {
        super(username, password, ROLE);
        this.bookingIds = new ArrayList<String>();
    }

    public ArrayList<String> getBookingIds() {
        return bookingIds;
    }

    public void addBookingId(String bookingId) {
        bookingIds.add(bookingId);
    }

    public boolean removeBookingId(String bookingId) {
        return bookingIds.remove(bookingId);
    }

    @Override
    public String getDashboardTitle() {
        return "CineBook - Customer Dashboard (" + username + ")";
    }
}
