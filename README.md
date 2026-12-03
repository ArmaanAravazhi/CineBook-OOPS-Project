# CineBook - Movie Ticket Booking System

Java Swing OOP project. Standard JDK only (no lambdas, streams, HashMap, enums, var, records).

## Structure
```
CineBook/
  src/cinebook/{Main.java, exception/, model/, service/, gui/}
  docs/{class-diagram.puml, sequence-diagram.puml, sequence-group-split.puml, state-diagram.puml, VIVA_MAPPING.md}
  build.sh / build.bat   compile into out/
  run.sh   / run.bat     run with assertions enabled (-ea)
```

## Build & Run (JDK 8+)
Linux/macOS: `./build.sh && ./run.sh`
Windows: `build.bat` then `run.bat`

Data files (`movies.txt`, `shows.txt`, `bookings.txt`, `ticket_<id>.txt`) are created in the working directory.

## Logins
| Role | Username | Password |
|---|---|---|
| Admin | admin | admin |
| Customer | user | 1234 |
| Customer (2nd user for demo) | user2 | 1234 |

Coupons: `SAVE10` (flat 10 off), `CINE20` (20% off).

## Diagrams
Render the `.puml` files with PlantUML (plantuml.com/plantuml or an IDE plugin).

## New features
- **Smart cluster finder**: set N, click *Find Best Seats* -> best block (CYAN) nearest the auditorium centre.
- **Anti-orphan rule**: bookings / group splits that would strand a single seat are rejected with a warning.
- **Split-bill groups**: *Create Group Split* holds seats (ORANGE, 90 s, code `GRP-101`...); friends use *Join Group Split* to pay only their own seat with their own coupon. Unpaid seats are released on expiry.
- **Observer sync**: *Open 2nd Window* -> log in as `user2` and watch holds/bookings update live in both windows.

Seat colours: GREEN available, YELLOW selected, CYAN recommended, ORANGE group held, RED booked (grey = held by another user).
