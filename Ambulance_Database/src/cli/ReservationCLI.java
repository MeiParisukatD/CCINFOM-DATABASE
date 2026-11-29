/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cli;

import dao.ReservationDAO;
import model.Reservation;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Scanner;

public class ReservationCLI {
    private final Scanner in = new Scanner(System.in);
    private final ReservationDAO dao = new ReservationDAO();
    private static final String[] STATES = {"Reserved", "Used", "Cancelled", "Superseded"};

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

    private Reservation askNew(String reqNo) {
        Reservation r = new Reservation();
        r.setResNo(ask("New reservation no.: "));
        r.setReqNo(reqNo != null ? reqNo : ask("Request no. (must be Scheduled): "));
        r.setAmbNo(ask("Ambulance no.: "));
        r.setBookedAt(askDateTime("Booking time (yyyy-MM-ddTHH:mm): "));
        r.setPlanFrom(askDateTime("Planned start (yyyy-MM-ddTHH:mm): "));
        r.setPlanTo(askDateTime("Planned end   (yyyy-MM-ddTHH:mm): "));
        r.setRemarks(askOptional("Remarks (Enter to skip): "));
        return r;
    }

    private void create() {
        try { report(dao.insert(askNew(null)), "Reservation saved."); }
        catch (java.sql.SQLException e) { System.out.println("Database error: " + e.getMessage()); }
    }

    private void supersede() {
        String old = ask("Booking to replace (res no.): ");
        try {
            Reservation oldR = dao.findById(old);
            if (oldR == null) { System.out.println("Not found."); return; }
            System.out.println("Replacing booking for request " + oldR.getReqNo() + ". Enter the NEW booking:");
            report(dao.supersede(old, askNew(oldR.getReqNo())), "Old booking superseded, new one saved.");
        } catch (java.sql.SQLException e) { System.out.println("Database error: " + e.getMessage()); }
    }

    private void cancel() {
        String no = ask("Res no. to cancel: ");
        if (!ask("Cancel " + no + "? (y/n): ").equalsIgnoreCase("y")) { System.out.println("Aborted."); return; }
        try { report(dao.cancel(no), "Cancelled."); }
        catch (java.sql.SQLException e) { System.out.println("Database error: " + e.getMessage()); }
    }

    private void edit() {
        String no = ask("Res no. to edit: ");
        try {
            Reservation r = dao.findById(no);
            if (r == null) { System.out.println("Not found."); return; }
            System.out.println("Current: " + r.getPlanFrom() + " to " + r.getPlanTo());
            var from = askDateTime("New planned start: ");
            var to   = askDateTime("New planned end: ");
            report(dao.updateTimes(no, from, to, askOptional("Remarks (Enter to skip): "),
                    r.getPlanFrom(), r.getPlanTo(), r.getRemarks()), "Updated.");
        } catch (java.sql.SQLException e) { System.out.println("Database error: " + e.getMessage()); }
    }

    private void delete() {
        String no = ask("Res no. to delete: ");
        if (!ask("Delete " + no + " permanently? (y/n): ").equalsIgnoreCase("y")) { System.out.println("Aborted."); return; }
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
            System.out.printf("%-10s %-10s %-10s %-16s %-16s %-16s %-11s %s%n",
                "RES_NO", "REQ_NO", "AMB_NO", "BOOKED", "PLAN FROM", "PLAN TO", "STATE", "REMARKS");
            for (Reservation r : list)
                System.out.printf("%-10s %-10s %-10s %-16s %-16s %-16s %-11s %s%n",
                    r.getResNo(), r.getReqNo(), r.getAmbNo(),
                    r.getBookedAt().toString().replace('T', ' '),
                    r.getPlanFrom().toString().replace('T', ' '),
                    r.getPlanTo().toString().replace('T', ' '),
                    r.getResStat(), r.getRemarks() == null ? "" : r.getRemarks());
                    System.out.println(list.size() + " result(s).");
        } catch (java.sql.SQLException e) { System.out.println("Database error: " + e.getMessage()); }
    }

    private void report(String error, String okMsg) { System.out.println(error == null ? okMsg : "Rejected: " + error); }

    // small helpers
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
    private LocalDateTime askDateTime(String label) {
        while (true) {
            try { return LocalDateTime.parse(ask(label)); }
            catch (Exception e) { System.out.println("Invalid format, try again."); }
        }
    }
    private String askChoice(String title, String[] options) {
        while (true) {
            System.out.println(title + ":");
            for (int i = 0; i < options.length; i++) System.out.println((i + 1) + ". " + options[i]);
            try {
                int n = Integer.parseInt(ask("Choose: "));
                if (n >= 1 && n <= options.length) return options[n - 1];
            } catch (NumberFormatException ignored) {}
            System.out.println("Invalid choice.");
        }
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