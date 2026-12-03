# CineBook - OOP Concept Mapping (5-minute viva)

| Concept | Class | Method / Location |
|---|---|---|
| **Inheritance** | `Seat` -> `RegularSeat`/`PremiumSeat`/`ReclinerSeat`; `User` -> `Customer`/`Admin`; `SeatHoldThread extends Thread`; `LoginDialog extends JDialog` | constructors via `super(...)` |
| **Polymorphism (overriding)** | `Seat` subclasses | `calculatePrice()`, `getType()`; `User` subclasses `getDashboardTitle()` |
| **Polymorphism (overloading)** | `SeatFactory`; `SeatHoldThread`; exceptions | `createSeat(type,r,c)` vs `createSeat(type,r,c,price)`; `SeatHoldThread(show,pos)` vs `(show,pos,ms)`; exception constructors |
| **Abstract classes** | `Seat`, `User` | `calculatePrice()`, `getDashboardTitle()` |
| **Interfaces** | `Payable`, `Cancellable`, `Exportable` -> `Booking`; `DiscountStrategy` | `calculateTotal()`, `calculateRefund()`/`cancel()`, `exportToText()`, `applyDiscount()` |
| **Comparable / Comparator** | `Movie`; `SeatCluster` | `Movie.compareTo()` (title) used in `BookingManager.getMoviesSorted()`; `SeatCluster.compareTo()` (distance to centre) used by `Collections.sort` in `Show.findBestCluster()` |
| **Cloneable / deep copy** | `Seat` | `clone()`; used in `Booking` constructor |
| **static / final** | `Seat` (`REGULAR`...), `Seat.seatId` (final), `Booking.TAX_RATE`, `FileHandler.*_FILE` | static constants; `final` fields |
| **Custom exceptions** | `SeatAlreadyBookedException`, `InvalidCouponException`, `ShowNotFoundException`, `OrphanSeatException` | `throw`: `Show.confirmSeat()`, `Show.validateNoOrphanSeats()`, `BookingManager.validateCoupon()`, `findShow()`, `payGroupSeat()`; `throws`: `createBooking()`, `createGroupSession()`; `catch`: `MainFrame.bookSelectedSeats()`, `createGroupSplit()`, `joinGroupSplit()` |
| **try/catch/finally** | `FileHandler` | `saveMovies()`, `loadMovies()`, `exportTicket()`, `closeQuietly()` |
| **Collections (ArrayList)** | `BookingManager`, `Customer`, `Booking`, `Theatre`, `GroupSession` | `movies/shows/bookings/users`, `groupSessions`, `observers`; `bookingIds`, `seats`, `groupSeats`, `paidSeatIds` (no HashMap: sessions found by linear `findGroupSession()`) |
| **Iterator** | `BookingManager`; `Booking` | `getUserBookings()`, `findShow()`, `removeMovie()` (`it.remove()`); `getSubtotal()` |
| **2D arrays** | `Show`; `SeatGridPanel` | `bookedSeats[][]`, `heldSeats[][]`; `JButton[][] buttons` |
| **StringBuffer** | `Booking`; `SeatFactory`; `Show` | `exportToText()`; `buildSeatId()`; `getSeatLabel()` |
| **StringTokenizer** | `FileHandler` | `loadMovies()`, `loadShows()`, `loadBookings()`, `applyBookedSeats()` |
| **Multithreading** | `SeatHoldThread`; `GroupHoldThread`; `Show`; `BookingManager` | `run()` (`Thread.sleep(60000)` / `90000`); `synchronized` `Show.holdSeat()`, `releaseSeat()`, `confirmSeat()`, `freeBookedSeat()`, `findBestCluster()`; `BookingManager.createGroupSession()`, `payGroupSeat()` (expiry locks the same monitor, so pay vs. expire cannot interleave) |
| **Swing Event Model (Delegation)** | `LoginDialog`; `SeatGridPanel`; `MainFrame`; `AdminPanel` | `ActionListener` in `createSeatButton()`, `loginButton`, `bookButton`; `ChangeListener` (`customerTabs`); `ListSelectionListener` (`bookingList`); `WindowAdapter.windowClosing()` |
| **Anonymous inner classes** | all `gui` classes; `Main` | every listener; `Runnable` in `Main.main()` and `SeatGridPanel.onShowUpdated()` (EDT refresh); `SeatHoldThread` subclass in `SeatGridPanel.startHoldThread()`; `DefaultListCellRenderer` in `AdminPanel` |
| **Layout Managers** | `LoginDialog`, `SeatGridPanel`, `MainFrame`, `AdminPanel` | `BorderLayout`, `GridLayout`, `FlowLayout` |
| **JScrollPane** | `MainFrame`; `AdminPanel` | `seatScroll` in `buildBookingTab()`; list scrolls |
| **File I/O** | `FileHandler` | `BufferedReader`/`BufferedWriter`: `saveMovies/Shows/Bookings()`, `load*()`, `exportTicket()` (`ticket_<id>.txt`) |
| **Singleton** | `BookingManager` | private constructor + `getInstance()` |
| **Factory Method** | `SeatFactory` | `createSeat()` |
| **Strategy** | `DiscountStrategy` -> `FlatDiscount`/`PercentDiscount`/`NoDiscount` | `BookingManager.validateCoupon()` selects; `applyDiscount()` in `createBooking()` |
| **Observer pattern** | `ShowObserver` (interface), `BookingManager` (subject), `SeatGridPanel` (observer) | `addObserver()`, `removeObserver()`, `notifyObservers(showId)` -> `onShowUpdated()` -> `SwingUtilities.invokeLater(new Runnable(){...refresh()})`; observer removed in `SeatGridPanel.shutdown()` on window close / show change / logout |
| **Smart cluster finder** | `Show`, `SeatCluster` | `findBestCluster(n)`: all contiguous free runs -> `ArrayList<SeatCluster>` -> `Collections.sort` -> best (prefers a run that creates no orphan); distance measured to centre `(rows/2.0, cols/2.0)` |
| **Anti-orphan rule** | `Show`, `OrphanSeatException` | `validateNoOrphanSeats(selected)`: a newly isolated free seat (both neighbours occupied / row edge) -> exception; called in `BookingManager.createBooking()`, `createGroupSession()` and by the GUI before group creation |
| **Split-bill group** | `GroupSession`, `GroupHoldThread`, `BookingManager` | `createGroupSession()` (hold + 90s thread), `findGroupSession()`, `payGroupSeat()` (one seat, own `Booking`, own coupon, ticket export); expiry frees ONLY unpaid seats |
| **Multi-window demo** | `MainFrame` | "Open 2nd Window" -> `openSecondWindow()` (second `LoginDialog` + `MainFrame(true)`); `user` / `user2` see each other's holds live |
| **Assertions** | `Show`; `SeatGridPanel` | `checkBounds()`, `getSeatTypeForRow()`; `toggleSeat()`; `Show.validateNoOrphanSeats()` bounds check (run with `java -ea`) |
