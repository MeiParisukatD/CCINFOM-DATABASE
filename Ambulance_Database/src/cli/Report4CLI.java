/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cli;

import dao.ReportFourDAO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;
import model.ReportFour;

public class Report4CLI {

    private final Scanner in = new Scanner(System.in);
    private final ReportFourDAO dao = new ReportFourDAO();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public void runReport() {
        System.out.println("=== Report 4: Deployment Attempts by Request Kind and Current State ===");
        System.out.println("Date boundaries are inclusive. Excludes next-day midnight boundary automatically.");

        LocalDate startDate = askDate("Start Date (yyyy-MM-dd): ");
        LocalDate endDate   = askDate("End Date   (yyyy-MM-dd): ");

        if (startDate.isAfter(endDate)) {
            System.out.println("Error: Start date cannot be after End date.");
            return;
        }

        LocalDateTime fromDt = startDate.atStartOfDay();
        LocalDateTime toDt   = endDate.plusDays(1).atStartOfDay();

        String reqType   = askOptional("Filter by Request Kind (Scheduled/Emergency, Enter to skip): ");
        String depStat   = askOptional("Filter by Deployment State (Assigned/EnRoute/AtPickup/Completed/Aborted): ");
        String brgyCode  = askOptional("Filter by Request Barangay Code (Enter to skip): ");
        String ambNo     = askOptional("Filter by Ambulance Reference (Enter to skip): ");
        Integer minAttempts = askOptionalInt("Minimum Attempt Count filter (Enter to skip): ");

        try {
            List<ReportFour> list = dao.generateReportFour(fromDt, toDt, reqType, depStat, brgyCode, ambNo, minAttempts);

            System.out.println("=========================================================================");
            System.out.println("REPORT 4: DEPLOYMENT ATTEMPTS SUMMARY");
            System.out.printf("Period: %s to %s%n", startDate.format(DATE_FMT), endDate.format(DATE_FMT));
            System.out.println("=========================================================================");

            if (list.isEmpty()) {
                System.out.println("No qualifying deployment attempts recorded within the selected parameters.");
                System.out.println("Explanation: Check if dates cover active deployments or if filters are too restrictive.");
                return;
            }

            System.out.printf("%-15s %-15s %-15s %-20s %-20s%n",
                    "REQUEST_KIND", "DEPLOY_STATE", "ATTEMPT_COUNT", "DISTINCT_REQUESTS", "DISTINCT_AMBULANCES");
            System.out.println("-------------------------------------------------------------------------");

            for (ReportFour row : list) {
                System.out.printf("%-15s %-15s %-15d %-20d %-20d%n",
                        row.getReqType(),
                        row.getDepStat(),
                        row.getAttemptCount(),
                        row.getDistinctReqCount(),
                        row.getDistinctAmbCount());
            }

            System.out.println("-------------------------------------------------------------------------");
            System.out.println("Note: Distinct request counts must NOT be summed across state groups");
            System.out.println("      because requests with aborted attempts appear in multiple groups.");

        }
        catch (SQLException e) {
            System.out.println("Database error generating Report 4: " + e.getMessage());
        }
    }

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
            String s = ask(label);
            try {
                return LocalDate.parse(s, DATE_FMT);
            } catch (Exception e) {
                System.out.println("Invalid date format. Please use yyyy-MM-dd (e.g. 2024-11-30).");
            }
        }
    }

    private Integer askOptionalInt(String label) {
        System.out.print(label);
        String s = in.nextLine().trim();
        if (s.isEmpty()) return null;
        try {
            int n = Integer.parseInt(s);
            if (n >= 0) return n;
        } catch (NumberFormatException ignored) {}
        System.out.println("Invalid integer. Using no minimum filter.");
        return null;
    }
}
