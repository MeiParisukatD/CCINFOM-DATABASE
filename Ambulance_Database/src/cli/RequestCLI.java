/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cli;

import dao.RequestDAO;
import model.Request;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Scanner;

public class RequestCLI {
    private final Scanner in = new Scanner(System.in);
    private final RequestDAO dao = new RequestDAO();

    private static final String[] STATES = {"Pending", "Accepted", "InService", "Completed", "Cancelled"};

    // CREATE
    public void createRequest() {
        Request r = new Request();
        r.setReqNo(ask("Request no. (e.g. RQ-2026-90001): "));

        String kind = "";
        while (!kind.equals("Scheduled") && !kind.equals("Emergency")) {
            kind = ask("Kind (Scheduled / Emergency): ");
        }
        r.setReqType(kind);

        r.setReceived(askDateTime("Received (yyyy-MM-ddTHH:mm, e.g. 2026-11-28T09:30): "));
        r.setCaller(ask("Caller: "));
        r.setPhone(askOptional("Phone (Enter to skip): "));
        r.setPatRef(ask("Transport reference: "));
        r.setPickup(ask("Pickup: "));
        r.setDest(askOptional("Destination (Enter to skip): "));
        r.setBrgyCode(ask("Barangay code: "));
        r.setBrgyName(ask("Barangay name: "));
        r.setReqStat("Pending");   // new requests always start Pending

        if (kind.equals("Scheduled")) {
            r.setApptAt(askDateTime("Appointment (yyyy-MM-ddTHH:mm): "));
            r.setApptRef(ask("Appointment reference: "));
        } else {
            r.setIncdType(askChoice("Incident type",
                new String[]{"RoadIncident", "MedicalTransport", "InjuryReport", "Assistance", "Other"}));
            r.setCallRef(ask("Call reference: "));
        }
        r.setRemarks(askOptional("Remarks (Enter to skip): "));

        try {
            System.out.println(dao.insert(r) ? "Saved!" : "Nothing saved.");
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
        System.out.println("Request no.   : " + r.getReqNo());
        System.out.println("Kind          : " + r.getReqType());
        System.out.println("State         : " + r.getReqStat());
        System.out.println("Received      : " + r.getReceived());
        System.out.println("Caller        : " + r.getCaller() + "  Phone: " + nz(r.getPhone()));
        System.out.println("Transport ref : " + r.getPatRef());
        System.out.println("Pickup        : " + r.getPickup());
        System.out.println("Destination   : " + nz(r.getDest()));
        System.out.println("Barangay      : " + r.getBrgyCode() + " - " + r.getBrgyName());
        if (r.getReqType().equals("Scheduled")) {
            System.out.println("Appointment   : " + r.getApptAt() + "  Ref: " + r.getApptRef());
        } else {
            System.out.println("Incident type : " + r.getIncdType() + "  Call ref: " + r.getCallRef());
        }
        System.out.println("Remarks       : " + nz(r.getRemarks()));
    }

    private String nz(String s) { return s == null ? "(none)" : s; }   // null -> readable text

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
            r.setPhone(keep("Phone", r.getPhone()));
            r.setPatRef(keep("Transport ref", r.getPatRef()));
            r.setPickup(keep("Pickup", r.getPickup()));
            r.setDest(keep("Destination", r.getDest()));
            r.setBrgyCode(keep("Barangay code", r.getBrgyCode()));
            r.setBrgyName(keep("Barangay name", r.getBrgyName()));
            r.setRemarks(keep("Remarks", r.getRemarks()));

            String newState = askOptionalChoice("New state", STATES);
            if (newState != null) {
                if ((newState.equals("Cancelled") || newState.equals("Pending"))
                        && dao.hasActiveDeployment(no)) {
                    System.out.println("Blocked: this request has an active deployment.");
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

    // DELETE
    public void deleteRequest() {
        String no = ask("Request no. to delete: ");
        try {
            if (dao.findById(no) == null) { System.out.println("No request with that number."); return; }
            if (dao.countDependents(no) > 0) {
                System.out.println("Cannot delete: it has reservations or deployments. Cancel it instead.");
                return;
            }
            String yn = ask("Delete " + no + " permanently? (y/n): ");
            if (yn.equalsIgnoreCase("y"))
                System.out.println(dao.delete(no) ? "Deleted." : "Nothing deleted.");
            else
                System.out.println("Cancelled.");
        } catch (java.sql.SQLException e) {
            System.out.println("Database error: " + e.getMessage());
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
    private LocalDateTime askDateTime(String label) {
        while (true) {
            try { return LocalDateTime.parse(ask(label)); }
            catch (Exception e) { System.out.println("Invalid format, try again."); }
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