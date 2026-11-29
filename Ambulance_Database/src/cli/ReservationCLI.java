/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cli;

import dao.RequestDAO;
import dao.ReservationDAO;
import model.Request;
import model.Reservation;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Scanner;

public class ReservationCLI {
    private final Scanner in = new Scanner(System.in);
    private final ReservationDAO dao = new ReservationDAO();
    private static final String[] STATES = {"Reserved", "Used", "Cancelled", "Superseded"};
    private static final int LIST_LIMIT = 25;

    public void menu() {
        while (true) {
            System.out.println("\n--- RESERVATIONS ---");
            System.out.println("1. Create  2. View  3. Search/list  4. Edit times/remarks");
            System.out.println("5. Cancel  6. Supersede (new ambulance/time)  7. Delete  0. Back");
            switch (ask("Choose: ")) {
                case "1" -> create();
                case "2" -> view();
                case "3" -> search();
                case "4" -> edit();
                case "5" -> cancel();
                case "6" -> supersede();
                case "7" -> delete();
                case "0" -> { return; }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    // GUIDED BOOKING
    // Asks for the booking details one at a time, checking each answer immediately.
    // Returns null if the user backs out. The final atomic check still happens in the DAO.
    // excludeResNo: the booking being replaced (supersede), so it does not block its own replacement.
    private Reservation askBooking(Request req, String excludeResNo) throws java.sql.SQLException {
        System.out.println("\nRequest " + req.getReqNo() + " | caller " + req.getCaller()
                + " | pickup " + req.getPickup());
        System.out.println("Received: " + fmt(req.getReceived()) + " | Appointment: " + fmt(req.getApptAt()));

        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime bookedAt;
        while (true) {
            bookedAt = askDateTimeDefault("Booking time (Enter = now " + fmt(now) + "): ", now);
            if (bookedAt.isBefore(req.getReceived())) {
                System.out.println("Booking time cannot be before the request was received ("
                        + fmt(req.getReceived()) + ").");
                continue;
            }
            break;
        }

        while (true) {
            String startLabel = "Planned start" + (req.getApptAt() == null ? "" :
                    " (Enter = appointment " + fmt(req.getApptAt()) + ")") + ": ";
            LocalDateTime from = askDateTimeDefault(startLabel, req.getApptAt());
            LocalDateTime to;
            while (true) {
                to = askDateTime("Planned end (yyyy-MM-ddTHH:mm): ");
                if (to.isAfter(from)) break;
                System.out.println("Planned end must be later than the start (" + fmt(from) + ").");
            }

            List<String[]> amb = dao.ambulanceChoices(from, to, excludeResNo);
            long free = amb.stream().filter(a -> a[4].equals("FREE")).count();

            System.out.println("\nOperational ambulances for " + fmt(from) + " to " + fmt(to) + ":");
            if (amb.isEmpty()) {
                System.out.println("  (no Operational ambulances)");
            } else {
                System.out.printf("%-3s %-8s %-22s %-6s %-4s %s%n", "#", "AMB_NO", "UNIT", "BASE", "CAP", "AVAILABILITY");
                for (int i = 0; i < amb.size(); i++) {
                    String[] a = amb.get(i);
                    System.out.printf("%-3d %-8s %-22s %-6s %-4s %s%n", i + 1, a[0], cut(a[1], 22), a[2], a[3],
                            a[4].equals("FREE") ? "free" : "BUSY - overlapping commitment");
                }
            }

            int pick = -1;
            while (free > 0) {
                int n = askNumber("Choose ambulance number (0 = change the times): ", 0, amb.size());
                if (n == 0) break;
                if (amb.get(n - 1)[4].equals("FREE")) { pick = n - 1; break; }
                System.out.println("That ambulance is busy in this window. Pick a free one.");
            }

            if (pick >= 0) {
                Reservation r = new Reservation();   // reservation number is generated on save
                r.setReqNo(req.getReqNo());
                r.setAmbNo(amb.get(pick)[0]);
                r.setBookedAt(bookedAt);
                r.setPlanFrom(from);
                r.setPlanTo(to);
                r.setRemarks(askOptional("Remarks (Enter to skip): "));
                return r;
            }
            String q = free == 0
                    ? "No ambulance is free in that window. Try different times? (y/n): "
                    : "Change the times? (y = yes, n = cancel): ";
            if (!yes(q)) return null;
        }
    }

    private void summary(Reservation r) {
        System.out.println("\n--- Please check ---");
        System.out.println("Request   : " + r.getReqNo());
        System.out.println("Ambulance : " + r.getAmbNo());
        System.out.println("Booked at : " + fmt(r.getBookedAt()));
        System.out.println("Planned   : " + fmt(r.getPlanFrom()) + " to " + fmt(r.getPlanTo()));
        System.out.println("Remarks   : " + (r.getRemarks() == null ? "(none)" : r.getRemarks()));
    }

    private void create() {
        try {
            List<Request> eligible = dao.eligibleRequests(LIST_LIMIT);
            if (eligible.isEmpty()) {
                System.out.println("No eligible requests. A request must be Scheduled, Pending or Accepted, "
                        + "and have no current Reserved booking.");
                return;
            }
            System.out.println("\nRequests that can take a booking (reservation number is assigned on save):");
            System.out.printf("%-3s %-15s %-16s %-16s %-20s %s%n",
                    "#", "REQ_NO", "APPOINTMENT", "RECEIVED", "CALLER", "PICKUP");
            for (int i = 0; i < eligible.size(); i++) {
                Request q = eligible.get(i);
                System.out.printf("%-3d %-15s %-16s %-16s %-20s %s%n", i + 1, q.getReqNo(),
                        fmt(q.getApptAt()), fmt(q.getReceived()), cut(q.getCaller(), 20), cut(q.getPickup(), 30));
            }
            if (eligible.size() == LIST_LIMIT)
                System.out.println("(showing the " + LIST_LIMIT + " most recently received; type a request no. for others)");

            Request chosen = null;
            while (chosen == null) {
                String s = ask("Choose # or type a request no. (0 = cancel): ");
                if (s.equals("0")) { System.out.println("Nothing saved."); return; }
                try {
                    int n = Integer.parseInt(s);
                    if (n >= 1 && n <= eligible.size()) chosen = eligible.get(n - 1);
                    else System.out.println("Enter a number from 1 to " + eligible.size() + ", or a request no.");
                } catch (NumberFormatException e) {
                    chosen = dao.findEligibleRequest(s);
                    if (chosen == null)
                        System.out.println("Not eligible: it must exist, be Scheduled, Pending/Accepted, "
                                + "and have no current Reserved booking.");
                }
            }

            Reservation r = askBooking(chosen, null);
            if (r == null) { System.out.println("Nothing saved."); return; }
            summary(r);
            if (!yes("Save this booking? (y/n): ")) { System.out.println("Aborted."); return; }

            String err = dao.insert(r);
            report(err, "Reservation saved as " + r.getResNo() + ".");
        } catch (java.sql.SQLException e) { System.out.println("Database error: " + e.getMessage()); }
    }

    private void supersede() {
        String old = ask("Booking to replace (res no.): ");
        try {
            Reservation oldR = dao.findById(old);
            if (oldR == null) { System.out.println("Not found."); return; }
            if (!"Reserved".equals(oldR.getResStat())) {
                System.out.println("Only a Reserved booking can be superseded (this one is "
                        + oldR.getResStat() + ").");
                return;
            }
            Request req = new RequestDAO().findById(oldR.getReqNo());
            if (req == null) { System.out.println("The request for this booking was not found."); return; }

            System.out.println("Replacing " + old + " (ambulance " + oldR.getAmbNo() + ", "
                    + fmt(oldR.getPlanFrom()) + " to " + fmt(oldR.getPlanTo()) + "). Enter the NEW booking:");
            Reservation nr = askBooking(req, old);
            if (nr == null) { System.out.println("Nothing changed."); return; }
            summary(nr);
            if (!yes("Supersede " + old + " with this booking? (y/n): ")) { System.out.println("Aborted."); return; }

            String err = dao.supersede(old, nr);
            report(err, "Old booking superseded; new booking saved as " + nr.getResNo() + ".");
        } catch (java.sql.SQLException e) { System.out.println("Database error: " + e.getMessage()); }
    }

    private void cancel() {
        String no = ask("Res no. to cancel: ");
        if (!yes("Cancel " + no + "? (y/n): ")) { System.out.println("Aborted."); return; }
        try { report(dao.cancel(no), "Cancelled."); }
        catch (java.sql.SQLException e) { System.out.println("Database error: " + e.getMessage()); }
    }

    private void edit() {
        String no = ask("Res no. to edit: ");
        try {
            Reservation r = dao.findById(no);
            if (r == null) { System.out.println("Not found."); return; }
            if (!"Reserved".equals(r.getResStat())) {
                System.out.println("Only Reserved bookings can be edited (this one is " + r.getResStat() + ").");
                return;
            }
            System.out.println("Ambulance " + r.getAmbNo() + " | current: " + fmt(r.getPlanFrom())
                    + " to " + fmt(r.getPlanTo()) + "\nPress Enter to keep a value.");

            LocalDateTime from, to;
            while (true) {
                from = askDateTimeKeep("New planned start", r.getPlanFrom());
                to   = askDateTimeKeep("New planned end", r.getPlanTo());
                if (!to.isAfter(from)) {
                    System.out.println("Planned end must be later than the start.");
                    continue;
                }
                if (dao.hasConflict(r.getAmbNo(), from, to, no)) {
                    System.out.println("Ambulance " + r.getAmbNo() + " already has a commitment overlapping that window.");
                    if (!yes("Try other times? (y/n): ")) { System.out.println("Nothing changed."); return; }
                    continue;
                }
                break;
            }
            System.out.print("Remarks [" + (r.getRemarks() == null ? "(none)" : r.getRemarks()) + "]: ");
            String rem = in.nextLine().trim();
            String remarks = rem.isEmpty() ? r.getRemarks() : rem;

            report(dao.updateTimes(no, from, to, remarks, r.getPlanFrom(), r.getPlanTo(), r.getRemarks()), "Updated.");
        } catch (java.sql.SQLException e) { System.out.println("Database error: " + e.getMessage()); }
    }

    private void delete() {
        String no = ask("Res no. to delete: ");
        if (!yes("Delete " + no + " permanently? (y/n): ")) { System.out.println("Aborted."); return; }
        try { report(dao.delete(no), "Deleted."); }
        catch (java.sql.SQLException e) { System.out.println("Database error: " + e.getMessage()); }
    }

    private void view() {
        String no = ask("Res no.: ");
        try {
            Reservation r = dao.findById(no);
            if (r == null) { System.out.println("Not found."); return; }
            System.out.println("Reservation: " + r.getResNo() + " | state " + r.getResStat());
            System.out.println("Booked at  : " + r.getBookedAt());
            System.out.println("Planned    : " + r.getPlanFrom() + " to " + r.getPlanTo());
            System.out.println("Remarks    : " + (r.getRemarks() == null ? "(none)" : r.getRemarks()));
            dao.findContext(no).forEach(System.out::println);
        } catch (java.sql.SQLException e) { System.out.println("Database error: " + e.getMessage()); }
    }

    private void search() {
        System.out.println("Leave blank to skip a filter.");
        String res = askOptional("Reservation no.: "), req = askOptional("Request no.: "), amb = askOptional("Ambulance no.: ");
        LocalDate from = askOptionalDate("Planned from (yyyy-MM-dd): "), to = askOptionalDate("Planned to (yyyy-MM-dd): ");
        String st = askOptionalChoice("State", STATES);
        if (from != null && to != null && from.isAfter(to)) { System.out.println("Start cannot be after end."); return; }
        try {
            var list = dao.search(res, req, amb, from, to, st);
            if (list.isEmpty()) { System.out.println("No reservations match those filters."); return; }
            System.out.printf("%-14s %-15s %-10s %-16s %-16s %-16s %-11s %s%n",
                "RES_NO", "REQ_NO", "AMB_NO", "BOOKED", "PLAN FROM", "PLAN TO", "STATE", "REMARKS");
            for (Reservation r : list)
                System.out.printf("%-14s %-15s %-10s %-16s %-16s %-16s %-11s %s%n",
                    r.getResNo(), r.getReqNo(), r.getAmbNo(),
                    fmt(r.getBookedAt()), fmt(r.getPlanFrom()), fmt(r.getPlanTo()),
                    r.getResStat(), r.getRemarks() == null ? "" : r.getRemarks());
            System.out.println(list.size() + " result(s).");
        } catch (java.sql.SQLException e) { System.out.println("Database error: " + e.getMessage()); }
    }

    private void report(String error, String okMsg) { System.out.println(error == null ? okMsg : "Rejected: " + error); }

    // small helpers
    private String fmt(LocalDateTime t) { return t == null ? "(none)" : t.toString().replace('T', ' '); }

    private String cut(String s, int max) {
        return s == null ? "" : (s.length() <= max ? s : s.substring(0, max - 1) + "~");
    }
    private String ask(String label) {
        String s;
        do { System.out.print(label); s = in.nextLine().trim(); }
        while (s.isEmpty());
        return s;
    }
    private String askOptional(String label) {
        System.out.print(label);
        String s = in.nextLine().trim();
        return s.isEmpty() ? null : s;
    }
    private boolean yes(String label) {
        System.out.print(label);
        return in.nextLine().trim().equalsIgnoreCase("y");
    }
    private int askNumber(String label, int min, int max) {
        while (true) {
            try {
                int n = Integer.parseInt(ask(label));
                if (n >= min && n <= max) return n;
            } catch (NumberFormatException ignored) {}
            System.out.println("Enter a number from " + min + " to " + max + ".");
        }
    }
    private LocalDateTime askDateTime(String label) {
        while (true) {
            try { return LocalDateTime.parse(ask(label)); }
            catch (Exception e) { System.out.println("Invalid format. Use yyyy-MM-ddTHH:mm, e.g. 2026-11-28T09:30."); }
        }
    }
    // Enter = use def (if there is one); otherwise keep asking
    private LocalDateTime askDateTimeDefault(String label, LocalDateTime def) {
        while (true) {
            String s = askOptional(label);
            if (s == null && def != null) return def;
            if (s == null) continue;
            try { return LocalDateTime.parse(s); }
            catch (Exception e) { System.out.println("Invalid format. Use yyyy-MM-ddTHH:mm, e.g. 2026-11-28T09:30."); }
        }
    }
    private LocalDateTime askDateTimeKeep(String title, LocalDateTime current) {
        return askDateTimeDefault(title + " [" + fmt(current) + "]: ", current);
    }
    private LocalDate askOptionalDate(String label) {
        while (true) {
            String s = askOptional(label);
            if (s == null) return null;
            try { return LocalDate.parse(s); }
            catch (Exception e) { System.out.println("Use yyyy-MM-dd."); }
        }
    }
    private String askOptionalChoice(String title, String[] options) {
        while (true) {
            System.out.println(title + " (Enter to skip):");
            for (int i = 0; i < options.length; i++) System.out.println((i + 1) + ". " + options[i]);
            String s = askOptional("Choose: ");
            if (s == null) return null;
            try {
                int n = Integer.parseInt(s);
                if (n >= 1 && n <= options.length) return options[n - 1];
            } catch (NumberFormatException ignored) {}
            System.out.println("Invalid choice.");
        }
    }
}