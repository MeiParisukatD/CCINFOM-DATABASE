/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cli;

import dao.CrewDAO;
import dao.DeploymentDAO;
import db.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;
import model.Deployment;
import model.enums.DeploymentStatus;

public class DeploymentCLI {

    private final Scanner in = new Scanner(System.in);
    private final DeploymentDAO dao = new DeploymentDAO();
    private final CrewDAO crewDao = new CrewDAO();
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    public void menu() {
        while (true) {
            System.out.println("\n=== Deployments ===");
            System.out.println("1. Create deployment");
            System.out.println("2. View deployment");
            System.out.println("3. Search / list deployments");
            System.out.println("4. Update milestones & status");
            System.out.println("5. Delete deployment");
            System.out.println("0. Back");
            String choice = ask("Choose: ");
            switch (choice) {
                case "1" -> createDeployment();
                case "2" -> viewDeployment();
                case "3" -> searchDeployments();
                case "4" -> updateMilestones();
                case "5" -> deleteDeployment();
                case "0" -> { return; }
                default  -> System.out.println("Invalid choice.");
            }
        }
    }

    // CREATE
    public void createDeployment() {
        try {
            System.out.println("\nThe deployment number is assigned automatically when you save.");
            Deployment d = new Deployment();
            
            d.setReqNo(ask("Request no. (REQ_NO): "));
            d.setAmbNo(ask("Ambulance no. (AMB_NO): "));
            d.setResNo(askOptional("Reservation no. (RES_NO, Enter if emergency): "));

            LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
            d.setAssigned(askDateTime("Assignment timestamp", now));
            d.setPlanEnd(askDateTime("Estimated end timestamp", d.getAssigned().plusHours(2)));

            d.setDepStat(DeploymentStatus.ASSIGNED);

            System.out.println("\n--- Please check ---");
            printDeployment(d);

            if (!yes("Save this deployment? (y/n): ")) {
                System.out.println("Not saved.");
                return;
            }

            if (dao.insert(d)) {
                System.out.println("Saved as " + d.getDepNo() + ".");
            } else {
                System.out.println("Nothing saved.");
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // READ
    public void viewDeployment() {
        String no = ask("Deployment no.: ");
        try {
            Deployment d = dao.findById(no);
            if (d == null) {
                System.out.println("No deployment with that number.");
                return;
            }
            printDeployment(d);
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private void printDeployment(Deployment d) {
        System.out.println("Deployment no.: " + (d.getDepNo() == null ? "(assigned on save)" : d.getDepNo()));
        System.out.println("Request no.   : " + d.getReqNo());
        System.out.println("Reservation   : " + nz(d.getResNo()));
        System.out.println("Ambulance no. : " + d.getAmbNo());
        System.out.println("Assigned time : " + d.getAssigned());
        System.out.println("Estimated end : " + d.getPlanEnd());
        System.out.println("Departed      : " + fmtDt(d.getDepartAt()));
        System.out.println("Arrived pickup: " + fmtDt(d.getArriveAt()));
        System.out.println("Arrived dest  : " + fmtDt(d.getDestAt()));
        System.out.println("Cleared       : " + fmtDt(d.getClearAt()));
        System.out.println("Status        : " + (d.getDepStat() == null ? "(none)" : d.getDepStat().getDatabaseValue()));
        System.out.println("End note      : " + nz(d.getEndNote()));
    }

    private String nz(String s) {
        return s == null ? "(none)" : s;
    }

    private String fmtDt(LocalDateTime dt) {
        return dt == null ? "(none)" : dt.format(FMT);
    }

    // SEARCH / LIST
    public void searchDeployments() {
        System.out.println("Leave a filter blank to skip it.");
        String depNo   = askOptional("Deployment no.: ");
        String reqNo   = askOptional("Request no.: ");
        String resNo   = askOptional("Reservation no.: ");
        String ambNo   = askOptional("Ambulance no.: ");
        String reqType = askOptional("Request kind (Scheduled/Emergency): ");
        DeploymentStatus status = askOptionalStatus("Deployment status");

        try {
            List<Deployment> list = dao.search(depNo, reqNo, resNo, ambNo, reqType, status, null, null);
            if (list.isEmpty()) {
                System.out.println("No deployments match those filters.");
                return;
            }
            System.out.printf("%-15s %-15s %-15s %-10s %-16s %-12s %-10s%n",
                    "DEP_NO", "REQ_NO", "RES_NO", "AMB_NO", "ASSIGNED", "STATUS", "CLEARED");
            for (Deployment d : list) {
                System.out.printf("%-15s %-15s %-15s %-10s %-16s %-12s %-10s%n",
                        d.getDepNo(),
                        d.getReqNo(),
                        nz(d.getResNo()),
                        d.getAmbNo(),
                        d.getAssigned().format(FMT),
                        d.getDepStat().getDatabaseValue(),
                        d.getClearAt() == null ? "No" : "Yes");
            }
            System.out.println(list.size() + " result(s).");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // UPDATE MILESTONES & STATUS
    public void updateMilestones() {
        String no = ask("Deployment no. to update: ");
        try {
            Deployment d = dao.findById(no);
            if (d == null) {
                System.out.println("No deployment with that number.");
                return;
            }
            Deployment original = dao.findById(no);
            printDeployment(d);

            System.out.println("\nSelect new state/milestone:");
            System.out.println("1. Set EnRoute (Departure)");
            System.out.println("2. Set AtPickup (Pickup Arrival)");
            System.out.println("3. Set Completed (All Milestones)");
            System.out.println("4. Set Aborted (Aborted Trip)");
            String sel = ask("Choice: ");

            switch (sel) {
                case "1" -> {
                    try (Connection c = DBConnection.getConnection()) {
                        crewDao.validateStaffingBeforeDeparture(c, d.getDepNo());
                    } catch (SQLException se) {
                        System.out.println("Validation failed: " + se.getMessage());
                        return;
                    }
                    d.setDepartAt(askDateTime("Departure time (departat)", LocalDateTime.now()));
                    d.setDepStat(DeploymentStatus.EN_ROUTE);
                }
                case "2" -> {
                    if (d.getDepartAt() == null) {
                        System.out.println("Cannot reach AtPickup: Departure timestamp (departat) must be recorded first.");
                        return;
                    }
                    d.setArriveAt(askDateTime("Pickup arrival time (arriveat)", LocalDateTime.now()));
                    d.setDepStat(DeploymentStatus.AT_PICKUP);
                }
                case "3" -> {
                    if (d.getDepartAt() == null || d.getArriveAt() == null) {
                        System.out.println("Cannot complete: Departure and Pickup arrival must be recorded first.");
                        return;
                    }
                    d.setDestAt(askDateTime("Destination arrival time (destat)", LocalDateTime.now()));
                    d.setClearAt(askDateTime("Clearance time (clearat)", d.getDestAt().plusMinutes(15)));
                    d.setDepStat(DeploymentStatus.COMPLETED);
                    d.setEndNote(askOptional("Completion note: "));
                }
                case "4" -> {
                    d.setClearAt(askDateTime("Clearance time (clearat)", LocalDateTime.now()));
                    d.setDepStat(DeploymentStatus.ABORTED);
                    d.setEndNote(ask("End note (REQUIRED for Aborted deployments): "));
                }
                default -> {
                    System.out.println("Invalid choice.");
                    return;
                }
            }

            if (dao.updateMilestones(d, original)) {
                System.out.println("Updated successfully.");
            } else {
                System.out.println("Not saved: this deployment was modified or removed by someone else after you opened it.");
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // DELETE
    public void deleteDeployment() {
        String no = ask("Deployment no. to delete: ");
        try {
            Deployment d = dao.findById(no);
            if (d == null) {
                System.out.println("No deployment with that number.");
                return;
            }
            if (d.getDepStat() == DeploymentStatus.ABORTED) {
                System.out.println("Cannot delete: Actual aborted deployment attempts MUST be preserved in the database for historical reports.");
                return;
            }
            if (dao.countCrewDependents(no) > 0) {
                System.out.println("Cannot delete: deployment has assigned crew members. Remove crew records first.");
                return;
            }
            if (yes("Delete " + no + " permanently? (y/n): ")) {
                System.out.println(dao.delete(no) ? "Deleted." : "Nothing deleted.");
            } else {
                System.out.println("Cancelled.");
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // GUIDED HELPERS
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

    private boolean yes(String label) {
        System.out.print(label);
        return in.nextLine().trim().equalsIgnoreCase("y");
    }

    private LocalDateTime askDateTime(String label, LocalDateTime defaultVal) {
        while (true) {
            System.out.print(label + " [Enter = " + defaultVal.format(FMT) + ", or yyyy-MM-ddTHH:mm]: ");
            String s = in.nextLine().trim();
            if (s.isEmpty()) return defaultVal;
            try {
                return LocalDateTime.parse(s, FMT);
            } catch (Exception e) {
                System.out.println("Invalid format. Use yyyy-MM-ddTHH:mm (e.g. 2024-11-30T14:30)");
            }
        }
    }

    private DeploymentStatus askOptionalStatus(String title) {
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
