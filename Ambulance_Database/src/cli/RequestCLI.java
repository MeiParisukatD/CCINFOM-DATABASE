/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cli;

import dao.RequestDAO;
import model.Request;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Scanner;

public class RequestCLI {
    private final Scanner in = new Scanner(System.in);
    private final RequestDAO dao = new RequestDAO();

    private static final String[] STATES = {"Pending", "Accepted", "InService", "Completed", "Cancelled"};
    private static final String PHONE_PATTERN = "[0-9+()\\- ]{7,20}";

    // CREATE
    public void createRequest() {
        try {
            System.out.println("\nThe request number is assigned automatically when you save.");
            Request r = new Request();
            String kind = askChoice("Kind", new String[]{"Scheduled", "Emergency"});
            r.setReqType(kind);

            r.setReceived(askReceived());
            r.setCaller(ask("Caller: "));
            r.setPhone(askPhone("Phone (Enter to skip): "));
            r.setPatRef(ask("Transport reference: "));
            r.setPickup(ask("Pickup: "));
            r.setDest(askOptional("Destination (Enter to skip): "));
            String[] brgy = askBarangay();
            r.setBrgyCode(brgy[0]);
            r.setBrgyName(brgy[1]);
            r.setReqStat("Pending");   // new requests always start Pending

            if (kind.equals("Scheduled")) {
                r.setApptAt(askAppointment(r.getReceived()));
                r.setApptRef(ask("Appointment reference: "));
            } else {
                r.setIncdType(askChoice("Incident type",
                    new String[]{"RoadIncident", "MedicalTransport", "InjuryReport", "Assistance", "Other"}));
                r.setCallRef(ask("Call reference: "));
            }
            r.setRemarks(askOptional("Remarks (Enter to skip): "));

            System.out.println("\n--- Please check ---");
            printRequest(r);
            if (!yes("Save this request? (y/n): ")) { System.out.println("Not saved."); return; }

            System.out.println(dao.insert(r) ? "Saved as " + r.getReqNo() + "." : "Nothing saved.");
        } catch (java.sql.SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // READ
    public void viewRequest() {
        String no = ask("Request no.: ");
        try {
            Request r = dao.findById(no);
            if (r == null) { System.out.println("No request with that number."); return; }
            printRequest(r);
            System.out.println("--- Related records ---");
            var ctx = dao.findContext(no);
            if (ctx.isEmpty()) System.out.println("(none yet)");
            ctx.forEach(System.out::println);
        } catch (java.sql.SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private void printRequest(Request r) {
        System.out.println("Request no.   : " + (r.getReqNo() == null ? "(assigned on save)" : r.getReqNo()));
        System.out.println("Kind          : " + r.getReqType());
        System.out.println("State         : " + r.getReqStat());
        System.out.println("Received      : " + fmt(r.getReceived()));
        System.out.println("Caller        : " + r.getCaller() + "  Phone: " + nz(r.getPhone()));
        System.out.println("Transport ref : " + r.getPatRef());
        System.out.println("Pickup        : " + r.getPickup());
        System.out.println("Destination   : " + nz(r.getDest()));
        System.out.println("Barangay      : " + r.getBrgyCode() + " - " + r.getBrgyName());
        if (r.getReqType().equals("Scheduled")) {
            System.out.println("Appointment   : " + fmt(r.getApptAt()) + "  Ref: " + r.getApptRef());
        } else {
            System.out.println("Incident type : " + r.getIncdType() + "  Call ref: " + r.getCallRef());
        }
        System.out.println("Remarks       : " + nz(r.getRemarks()));
    }

    private String nz(String s) { return s == null ? "(none)" : s; }   // null -> readable text

    private String fmt(LocalDateTime t) { return t == null ? "(none)" : t.toString().replace('T', ' '); }

    // SEARCH / LIST
    public void searchRequests() {
        System.out.println("Leave a filter blank to skip it.");
        String reqNo  = askOptional("Request no.: ");
        String caller = askOptional("Caller contains: ");
        String patRef = askOptional("Transport ref: ");
        String pickup = askOptional("Pickup contains: ");
        String brgy   = askOptional("Barangay code: ");
        String kind   = askOptionalChoice("Kind", new String[]{"Scheduled", "Emergency"});
        String state  = askOptionalChoice("State", STATES);
        LocalDate from = askOptionalDate("From date (yyyy-MM-dd): ");
        LocalDate to   = askOptionalDate("To date (yyyy-MM-dd): ");

        if (from != null && to != null && from.isAfter(to)) {
            System.out.println("Start date cannot be after end date.");
            return;
        }
        try {
            var list = dao.search(reqNo, caller, patRef, pickup, brgy, kind, state, from, to);
            if (list.isEmpty()) { System.out.println("No requests match those filters."); return; }
            System.out.printf("%-15s %-10s %-16s %-20s %-14s %-24s %-24s %-10s%n",
                "REQ_NO", "KIND", "RECEIVED", "CALLER", "TRANSPORT", "PICKUP", "DESTINATION", "STATE");
            for (Request r : list) {
                System.out.printf("%-15s %-10s %-16s %-20s %-14s %-24s %-24s %-10s%n",
                    r.getReqNo(), r.getReqType(),
                    r.getReceived().toString().replace('T', ' '),
                    cut(r.getCaller(), 20), cut(r.getPatRef(), 14),
                    cut(r.getPickup(), 24), cut(nz(r.getDest()), 24), r.getReqStat());
            }
            System.out.println(list.size() + " result(s).");
        } catch (java.sql.SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // shortens long text so the table columns stay lined up
    private String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "~";
    }

    // UPDATE
    public void updateRequest() {
        String no = ask("Request no. to update: ");
        try {
            Request r = dao.findById(no);
            if (r == null) { System.out.println("No request with that number."); return; }
            Request original = dao.findById(no);
            printRequest(r);
            System.out.println("\nPress Enter to keep the current value.");

            r.setCaller(keep("Caller", r.getCaller()));
            r.setPhone(keepPhone("Phone", r.getPhone()));
            r.setPatRef(keep("Transport ref", r.getPatRef()));
            r.setPickup(keep("Pickup", r.getPickup()));
            r.setDest(keep("Destination", r.getDest()));
            if (yes("Change barangay? (y/n, Enter = no): ")) {
                String[] brgy = askBarangay();
                r.setBrgyCode(brgy[0]);
                r.setBrgyName(brgy[1]);
            }
            r.setRemarks(keep("Remarks", r.getRemarks()));

            String newState = askOptionalChoice("New state", STATES);
            if (newState != null) {
                if ((newState.equals("Cancelled") || newState.equals("Pending"))
                        && dao.hasActiveDeployment(no)) {
                    System.out.println("Blocked: this request has an active deployment.");
                    return;
                }
                if (newState.equals("Cancelled") && dao.hasReservedBooking(no)) {
                    System.out.println("Blocked: this request has a Reserved booking. "
                            + "Cancel or supersede the booking first.");
                    return;
                }
                r.setReqStat(newState);
            }
            if (dao.update(r, original)) {
                System.out.println("Updated.");
            } else {
                System.out.println("Not saved: this request was changed or removed by someone else "
                        + "after you opened it. Open it again and redo your change.");
            }
        } catch (java.sql.SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private String keep(String label, String current) {
        System.out.print(label + " [" + (current == null ? "(none)" : current) + "]: ");
        String s = in.nextLine().trim();
        return s.isEmpty() ? current : s;
    }

    private String keepPhone(String label, String current) {
        while (true) {
            String s = keep(label, current);
            if (s == null || s.equals(current) || s.matches(PHONE_PATTERN)) return s;
            System.out.println("Phone should have 7-20 characters: digits, spaces, +, -, ( ).");
        }
    }

    // DELETE
    public void deleteRequest() {
        String no = ask("Request no. to delete: ");
        try {
            if (dao.findById(no) == null) { System.out.println("No request with that number."); return; }
            if (dao.countDependents(no) > 0) {
                System.out.println("Cannot delete: it has reservations or deployments. Cancel it instead.");
                return;
            }
            if (yes("Delete " + no + " permanently? (y/n): "))
                System.out.println(dao.delete(no) ? "Deleted." : "Nothing deleted.");
            else
                System.out.println("Cancelled.");
        } catch (java.sql.SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // GUIDED INPUT (each field is checked as soon as it is typed)
    private LocalDateTime askReceived() {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        while (true) {
            LocalDateTime t = askDateTimeDefault(
                "Received (Enter = now " + fmt(now) + ", or yyyy-MM-ddTHH:mm): ", now);
            if (t.isAfter(LocalDateTime.now())) {
                System.out.println("Received time cannot be in the future.");
                continue;
            }
            return t;
        }
    }

    private LocalDateTime askAppointment(LocalDateTime received) {
        while (true) {
            LocalDateTime t = askDateTime("Appointment (yyyy-MM-ddTHH:mm): ");
            if (t.isBefore(received)) {
                System.out.println("Appointment cannot be before the request was received (" + fmt(received) + ").");
                continue;
            }
            return t;
        }
    }

    private String askPhone(String label) {
        while (true) {
            String s = askOptional(label);
            if (s == null || s.matches(PHONE_PATTERN)) return s;
            System.out.println("Phone should have 7-20 characters: digits, spaces, +, -, ( ).");
        }
    }

    // pick from the barangays already in the register, so a code never gets two different names
    private String[] askBarangay() throws java.sql.SQLException {
        List<String[]> list = dao.barangays();
        while (true) {
            System.out.println("Barangay:");
            for (int i = 0; i < list.size(); i++)
                System.out.println("  " + (i + 1) + ". " + list.get(i)[0] + " - " + list.get(i)[1]);
            int other = list.size() + 1;
            System.out.println("  " + other + ". New barangay (enter code and name)");
            int n = askNumber("Choose: ", 1, other);
            if (n < other) return list.get(n - 1);

            String code = ask("New barangay code: ");
            String existing = null;
            for (String[] b : list)
                if (b[0].equalsIgnoreCase(code)) existing = b[0] + " - " + b[1];
            if (existing != null) {
                System.out.println("That code already exists (" + existing + "). Choose it from the list.");
                continue;
            }
            return new String[]{code, ask("New barangay name: ")};
        }
    }

    // HELPERS
    private String ask(String label) {
        String s;
        do { System.out.print(label); s = in.nextLine().trim(); }
        while (s.isEmpty());                       // required: keep asking
        return s;
    }
    private String askOptional(String label) {
        System.out.print(label);
        String s = in.nextLine().trim();
        return s.isEmpty() ? null : s;             // blank becomes NULL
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
    private LocalDateTime askDateTimeDefault(String label, LocalDateTime def) {
        while (true) {
            String s = askOptional(label);
            if (s == null && def != null) return def;
            if (s == null) continue;
            try { return LocalDateTime.parse(s); }
            catch (Exception e) { System.out.println("Invalid format. Use yyyy-MM-ddTHH:mm, e.g. 2026-11-28T09:30."); }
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