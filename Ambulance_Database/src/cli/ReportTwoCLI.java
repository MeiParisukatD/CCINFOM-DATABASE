/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cli;

import dao.ReportTwoDAO;
import dao.ReportTwoDAO.ParticipationRow;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import model.enums.DeploymentStatus;
import model.enums.VehicleStatus;

public class ReportTwoCLI {
    private final Scanner in = new Scanner(System.in);
    private final ReportTwoDAO dao = new ReportTwoDAO();

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // MENU
    public void menu() {
        while (true) {
            System.out.println("\n=== Report 2: Ambulance Deployment Participation ===");
            System.out.println("1. Run deployment participation report");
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
        String ambNo             = askOptional("Ambulance no. (exact): ");
        String baseCode          = askOptional("Base code: ");
        VehicleStatus status     = askOptionalVehicleStatus("Vehicle status");
        DeploymentStatus depStat = askOptionalDeploymentStatus("Deployment status");
        int minAttempts          = askNonNegativeIntDefault("Minimum attempts (Enter = 0): ", 0);

        List<ParticipationRow> rows;
        try {
            rows = dao.deploymentParticipationReport(
                    regEnd, assignedFrom, assignedTo, ambNo, baseCode, status, depStat, minAttempts);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid report parameters: " + e.getMessage());
            return;
        } catch (SQLException e) {
            System.out.println("Database error while generating report: " + e.getMessage());
            return;
        }

        // Report Header Metadata
        System.out.println("\n======================================================================");
        System.out.println("Report         : Ambulance Deployment Participation");
        System.out.println("Inclusive Dates: " + assignedFrom + " to " + assignedTo);
        System.out.println("Date Basis     : Deployment assignment timestamp (registered <= " + regEnd + ")");
        System.out.println("Active Filters : " + formatActiveFilters(ambNo, baseCode, status, depStat));
        System.out.println("Minimum Count  : >= " + minAttempts + " deployment attempt(s)");
        System.out.println("Note           : Counts reflect recorded deployment activity only, not vehicle");
        System.out.println("                 availability, operational fitness, or completed-service rate.");
        System.out.println("======================================================================");

        if (rows.isEmpty()) {
            System.out.println("No ambulances matched the selected registration cutoff, filters, and minimum attempt threshold.");
            return;
        }

        System.out.printf("%-10s %-18s %-8s %-18s %-13s %8s %8s %-17s %-17s%n",
                "AMB_NO", "UNIT_NAME", "BASE", "BASE_NAME", "VEH_STAT",
                "ATTEMPTS", "REQUESTS", "FIRST_ASSIGNED", "LAST_ASSIGNED");

        int totalAttempts = 0;
        for (ParticipationRow r : rows) {
            totalAttempts += r.attemptCount();
            System.out.printf("%-10s %-18s %-8s %-18s %-13s %8d %8d %-17s %-17s%n",
                    r.ambNo(),
                    cut(r.unitName(), 18),
                    cut(r.baseCode(), 8),
                    cut(r.baseName(), 18),
                    r.vehStat().getDatabaseValue(),
                    r.attemptCount(),
                    r.distinctRequestCount(),
                    fmt(r.firstAssignment()),
                    fmt(r.lastAssignment()));
        }
        System.out.println(rows.size() + " ambulance(s) listed | " + totalAttempts + " total deployment attempt(s).");
    }

    // FORMATTING HELPERS
    private String formatActiveFilters(
            String ambNo,
            String baseCode,
            VehicleStatus status,
            DeploymentStatus depStat) {
        List<String> filters = new ArrayList<>();
        if (ambNo != null)    filters.add("Amb No = " + ambNo);
        if (baseCode != null) filters.add("Base = " + baseCode);
        if (status != null)   filters.add("Vehicle Status = " + status.getDatabaseValue());
        if (depStat != null)  filters.add("Deployment Status = " + depStat.getDatabaseValue());
        return filters.isEmpty() ? "None (All Units & Deployment Statuses)" : String.join(", ", filters);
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

    private VehicleStatus askOptionalVehicleStatus(String title) {
        VehicleStatus[] values = VehicleStatus.values();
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

    private DeploymentStatus askOptionalDeploymentStatus(String title) {
        DeploymentStatus[] values = DeploymentStatus.values();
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