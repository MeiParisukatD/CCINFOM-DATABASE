/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cli;

import dao.ReportDAO;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

public class ReportCLI {
    private final Scanner in = new Scanner(System.in);
    private final ReportDAO dao = new ReportDAO();

    private static final String[] KINDS  = {"Scheduled", "Emergency"};
    private static final String[] STATES = {"Pending", "Accepted", "InService", "Completed", "Cancelled"};

    public void report1() {
        System.out.println("\nREPORT 1: Requests by Barangay, Kind, and Current State (Owner: Member 1)");

        LocalDate from = askDate("From received date (yyyy-MM-dd): ");
        LocalDate to   = askDate("To received date   (yyyy-MM-dd): ");
        if (from.isAfter(to)) {
            System.out.println("Start date cannot be after end date.");
            return;
        }

        String brgy  = askOptional("Barangay code (Enter = all): ");
        String kind  = askOptionalFrom("Kind", KINDS);
        String state = askOptionalFrom("State", STATES);
        int min      = askMinimum();

        try {
            List<String[]> rows = dao.requestsByBarangay(from, to, brgy, kind, state, min);

            System.out.println("\nDate basis: received time, " + from + " to " + to + " (inclusive).");
            System.out.println("Filters: barangay=" + show(brgy) + ", kind=" + show(kind)
                    + ", state=" + show(state) + ", minimum count=" + min);
            System.out.println("Note: states are the CURRENT states, not the states as of " + to + ".");

            if (rows.isEmpty()) {
                System.out.println("\nNo requests matched. Possible reasons: nothing was received in that "
                        + "period, the filters are too narrow, or the minimum count is too high.");
                return;
            }

            System.out.printf("%n%-8s %-18s %-10s %-10s %s%n", "BRGY", "BARANGAY", "KIND", "STATE", "COUNT");
            int total = 0;
            for (String[] r : rows) {
                System.out.printf("%-8s %-18s %-10s %-10s %s%n", r[0], r[1], r[2], r[3], r[4]);
                total += Integer.parseInt(r[4]);
            }
            System.out.println("Rows: " + rows.size() + " | Requests in these rows: " + total);
        } catch (java.sql.SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // input helpers
    private LocalDate askDate(String label) {
        while (true) {
            System.out.print(label);
            try {
                return LocalDate.parse(in.nextLine().trim());
            } catch (Exception e) {
                System.out.println("Use the format yyyy-MM-dd.");
            }
        }
    }

    private String askOptional(String label) {
        System.out.print(label);
        String s = in.nextLine().trim();
        return s.isEmpty() ? null : s;
    }

    private String askOptionalFrom(String title, String[] options) {
        while (true) {
            System.out.println(title + " (Enter = all):");
            for (int i = 0; i < options.length; i++) {
                System.out.println("  " + (i + 1) + ". " + options[i]);
            }
            String s = askOptional("Choose: ");
            if (s == null) return null;
            try {
                int n = Integer.parseInt(s);
                if (n >= 1 && n <= options.length) return options[n - 1];
            } catch (NumberFormatException ignored) { }
            System.out.println("Invalid choice.");
        }
    }

    private int askMinimum() {
        while (true) {
            System.out.print("Minimum group count (Enter = 0): ");
            String s = in.nextLine().trim();
            if (s.isEmpty()) return 0;
            try {
                int n = Integer.parseInt(s);
                if (n >= 0) return n;
            } catch (NumberFormatException ignored) { }
            System.out.println("Enter a whole number, 0 or higher.");
        }
    }

    private String show(String s) {
        return s == null ? "all" : s;
    }
}