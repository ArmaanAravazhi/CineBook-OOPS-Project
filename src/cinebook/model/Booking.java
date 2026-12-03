package cinebook.model;

import java.util.ArrayList;
import java.util.Iterator;

public class Booking implements Payable, Cancellable, Exportable {
    public static final String CONFIRMED = "CONFIRMED";
    public static final String CANCELLED = "CANCELLED";
    public static final double TAX_RATE = 0.05;
    public static final double REFUND_RATE = 0.80;

    private String bookingId;
    private String username;
    private Show show;
    private ArrayList<Seat> seats;
    private double discountAmount;
    private double taxRate;
    private String status;

    public Booking(String bookingId, String username, Show show,
                   ArrayList<Seat> seats, double discountAmount) {
        this.bookingId = bookingId;
        this.username = username;
        this.show = show;
        this.seats = new ArrayList<Seat>();
        Iterator<Seat> it = seats.iterator();
        while (it.hasNext()) {
            this.seats.add(it.next().clone());
        }
        this.discountAmount = discountAmount;
        this.taxRate = TAX_RATE;
        this.status = CONFIRMED;
    }

    public double getSubtotal() {
        double subtotal = 0;
        Iterator<Seat> it = seats.iterator();
        while (it.hasNext()) {
            subtotal += it.next().calculatePrice();
        }
        return subtotal;
    }

    @Override
    public double calculateTotal() {
        double afterDiscount = getSubtotal() - discountAmount;
        if (afterDiscount < 0) {
            afterDiscount = 0;
        }
        return afterDiscount + (afterDiscount * taxRate);
    }

    @Override
    public double calculateRefund() {
        return calculateTotal() * REFUND_RATE;
    }

    @Override
    public void cancel() {
        if (CANCELLED.equals(status)) {
            return;
        }
        Iterator<Seat> it = seats.iterator();
        while (it.hasNext()) {
            Seat s = it.next();
            show.freeBookedSeat(s.getRow(), s.getCol());
        }
        status = CANCELLED;
    }

    @Override
    public String exportToText() {
        StringBuffer sb = new StringBuffer();
        String line = "========================================\n";
        String thin = "----------------------------------------\n";
        sb.append(line);
        sb.append("            CINEBOOK TICKET\n");
        sb.append(line);
        sb.append("Booking ID : ").append(bookingId).append("\n");
        sb.append("Customer   : ").append(username).append("\n");
        sb.append("Status     : ").append(status).append("\n");
        sb.append(thin);
        sb.append("Movie      : ").append(show.getMovie().getTitle()).append("\n");
        sb.append("Genre      : ").append(show.getMovie().getGenre()).append("\n");
        sb.append("Duration   : ").append(show.getMovie().getDurationMins()).append(" min\n");
        sb.append("Show ID    : ").append(show.getShowId()).append("\n");
        sb.append("Show Time  : ").append(show.getShowTime()).append("\n");
        sb.append(thin);
        sb.append("Seats:\n");
        Iterator<Seat> it = seats.iterator();
        while (it.hasNext()) {
            Seat s = it.next();
            sb.append("  ").append(s.getSeatId()).append(" (").append(s.getType()).append(")")
              .append("  ").append(String.format("%.2f", s.calculatePrice())).append("\n");
        }
        sb.append(thin);
        sb.append(String.format("Subtotal   : %.2f\n", getSubtotal()));
        sb.append(String.format("Discount   : -%.2f\n", discountAmount));
        sb.append(String.format("Tax (%.0f%%)  : %.2f\n", taxRate * 100,
                Math.max(0, getSubtotal() - discountAmount) * taxRate));
        sb.append(String.format("TOTAL      : %.2f\n", calculateTotal()));
        sb.append(line);
        return sb.toString();
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getUsername() {
        return username;
    }

    public Show getShow() {
        return show;
    }

    public ArrayList<Seat> getSeats() {
        return seats;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public double getTaxRate() {
        return taxRate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return bookingId + " | " + show.getMovie().getTitle() + " | " + show.getShowTime()
                + " | " + seats.size() + " seat(s) | " + status;
    }
}
