/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cli;

import dao.ReportThreeDAO;
import dao.ReportThreeDAO.ParticipationRow;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import model.enums.CrewRole;
import model.enums.JobRole;
import model.enums.StaffStatus;

public class ReportThreeCLI {
    private final Scanner in = new Scanner(System.in);
    private final ReportThreeDAO dao = new ReportThreeDAO();

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // MENU
    public void menu() {
        while (true) {
            System.out.println("\n=== Report 3: Personnel Deployment Participation ===");
            System.out.println("1. Run personnel deployment participation report");
            System.out.println("0. Back");

            String choice = ask("Choose: ");
            switch (choice) {
                case "1" -> runReport();
                case "0" -> { return; }
                default  -> System.out.println("Invalid choice.");
            }
        }
    }

    // REPORT
    public void runReport() {
        LocalDate today = LocalDate.now();
        System.out.println("\n--- Report Parameters ---");

        LocalDate regEnd = askDateDefault(
                "Registered on or before (Enter = today " + today + ", or yyyy-MM-dd): ", today);

        LocalDate assignedFrom = askDate("Assigned from date (yyyy-MM-dd): ");
        LocalDate assignedTo   = askDateDefault(
                "Assigned to date (Enter = today " + today + ", or yyyy-MM-dd): ", today);

        if (assignedFrom.isAfter(assignedTo)) {
            System.out.println("Start date cannot be after end date.");
            return;
        }

        System.out.println("Leave optional filters blank to include all.");
        String perNo          = askOptional("Personnel no. (exact): ");
        String baseCode       = askOptional("Base code: ");
        JobRole jobRole       = askOptionalJobRole("Job role");
        StaffStatus staffStat = askOptionalStaffStatus("Staff status");
        CrewRole assignedRole = askOptionalCrewRole("Assigned crew role");
        int minAssignments    = askNonNegativeIntDefault("Minimum assignments (Enter = 0): ", 0);

        List<ParticipationRow> rows;
        try {
            rows = dao.deploymentParticipationReport(
                    regEnd, assignedFrom, assignedTo, perNo, baseCode, jobRole, staffStat, assignedRole, minAssignments);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid report parameters: " + e.getMessage());
            return;
        } catch (SQLException e) {
            System.out.println("Database error while generating report: " + e.getMessage());
            return;
        }

        // Report Header Metadata
        System.out.println("\n=========================================================================================================");
        System.out.println("Report         : Personnel Deployment Participation");
        System.out.println("Inclusive Dates: " + assignedFrom + " to " + assignedTo);
        System.out.println("Date Basis     : Crew assignment timestamp (registered <= " + regEnd + ")");
        System.out.println("Active Filters : " + formatActiveFilters(perNo, baseCode, jobRole, staffStat, assignedRole));
        System.out.println("Minimum Count  : >= " + minAssignments + " deployment assignment(s)");
        System.out.println("Note           : Counts reflect recorded crew assignments only, not worked hours,");
        System.out.println("                 historical permissions, availability, unique patients, or qualifications.");
        System.out.println("=========================================================================================================");

        if (rows.isEmpty()) {
            System.out.println("No personnel matched the selected registration cutoff, filters, and minimum assignment threshold.");
            return;
        }

        System.out.printf("%-10s %-22s %-18s %-12s %-8s %-18s %11s %8s %-17s %-17s%n",
                "PER_NO", "NAME", "JOB_ROLE", "STAFF_STAT", "BASE", "BASE_NAME",
                "ASSIGNMENTS", "REQUESTS", "FIRST_ASSIGNED", "LAST_ASSIGNED");

        int totalAssignments = 0;
        for (ParticipationRow r : rows) {
            totalAssignments += r.assignmentCount();
            String fullName = r.lastName() + ", " + r.firstName();
            String jobLabel = r.jobRole() == null ? null : r.jobRole().getDatabaseValue();
            String statLabel = r.staffStat() == null ? null : r.staffStat().getDatabaseValue();

            System.out.printf("%-10s %-22s %-18s %-12s %-8s %-18s %11d %8d %-17s %-17s%n",
                    r.perNo(),
                    cut(fullName, 22),
                    cut(jobLabel, 18),
                    cut(statLabel, 12),
                    cut(r.baseCode(), 8),
                    cut(r.baseName(), 18),
                    r.assignmentCount(),
                    r.distinctRequestCount(),
                    fmt(r.firstAssigned()),
                    fmt(r.lastAssigned()));
        }
        System.out.println(rows.size() + " personnel listed | " + totalAssignments + " total deployment assignment(s).");
    }

    // FORMATTING HELPERS
    private String formatActiveFilters(
            String perNo,
            String baseCode,
            JobRole jobRole,
            StaffStatus staffStat,
            CrewRole assignedRole) {
        List<String> filters = new ArrayList<>();
        if (perNo != null)        filters.add("Per No = " + perNo);
        if (baseCode != null)     filters.add("Base = " + baseCode);
        if (jobRole != null)      filters.add("Job Role = " + jobRole.getDatabaseValue());
        if (staffStat != null)    filters.add("Staff Status = " + staffStat.getDatabaseValue());
        if (assignedRole != null) filters.add("Assigned Role = " + assignedRole.getDatabaseValue());
        return filters.isEmpty() ? "None (All Personnel & Assigned Roles)" : String.join(", ", filters);
    }

    private String fmt(LocalDateTime t) {
        return t == null ? "(none)" : t.format(TS_FMT);
    }

    private String cut(String s, int max) {
        if (s == null) return "(none)";
        return s.length() <= max ? s : s.substring(0, max - 1) + "~";
    }

    // INPUT HELPERS
    private String ask(String label) {
        String s;
        do {
            System.out.print(label);
            s = in.nextLine().trim();
        } while (s.isEmpty());
        return s;
    }

    private String askOptional(String label) {
        System.out.print(label);
        String s = in.nextLine().trim();
        return s.isEmpty() ? null : s;
    }

    private LocalDate askDate(String label) {
        while (true) {
            try {
                return LocalDate.parse(ask(label));
            } catch (Exception e) {
                System.out.println("Use yyyy-MM-dd.");
            }
        }
    }

    private LocalDate askDateDefault(String label, LocalDate def) {
        while (true) {
            String s = askOptional(label);
            if (s == null) return def;
            try {
                return LocalDate.parse(s);
            } catch (Exception e) {
                System.out.println("Use yyyy-MM-dd.");
            }
        }
    }

    private int askNonNegativeIntDefault(String label, int def) {
        while (true) {
            String s = askOptional(label);
            if (s == null) return def;
            try {
                int n = Integer.parseInt(s);
                if (n >= 0) return n;
            } catch (NumberFormatException ignored) {}
            System.out.println("Enter 0 or a positive whole number.");
        }
    }

    private JobRole askOptionalJobRole(String title) {
        JobRole[] values = JobRole.values();
        while (true) {
            System.out.println(title + " (Enter to skip):");
            for (int i = 0; i < values.length; i++) {
                System.out.println((i + 1) + ". " + values[i].getDatabaseValue());
            }
            String s = askOptional("Choose: ");
            if (s == null) return null;
            try {
                int n = Integer.parseInt(s);
                if (n >= 1 && n <= values.length) return values[n - 1];
            } catch (NumberFormatException ignored) {}
            System.out.println("Invalid choice.");
        }
    }

    private StaffStatus askOptionalStaffStatus(String title) {
        StaffStatus[] values = StaffStatus.values();
        while (true) {
            System.out.println(title + " (Enter to skip):");
            for (int i = 0; i < values.length; i++) {
                System.out.println((i + 1) + ". " + values[i].getDatabaseValue());
            }
            String s = askOptional("Choose: ");
            if (s == null) return null;
            try {
                int n = Integer.parseInt(s);
                if (n >= 1 && n <= values.length) return values[n - 1];
            } catch (NumberFormatException ignored) {}
            System.out.println("Invalid choice.");
        }
    }

    private CrewRole askOptionalCrewRole(String title) {
        CrewRole[] values = CrewRole.values();
        while (true) {
            System.out.println(title + " (Enter to skip):");
            for (int i = 0; i < values.length; i++) {
                System.out.println((i + 1) + ". " + values[i].getDatabaseValue());
            }
            String s = askOptional("Choose: ");
            if (s == null) return null;
            try {
                int n = Integer.parseInt(s);
                if (n >= 1 && n <= values.length) return values[n - 1];
            } catch (NumberFormatException ignored) {}
            System.out.println("Invalid choice.");
        }
    }
}
