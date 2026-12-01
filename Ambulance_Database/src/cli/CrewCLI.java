/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cli;

import dao.CrewDAO;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;
import model.Crew;
import model.enums.CrewRole;

public class CrewCLI {

    private final Scanner in = new Scanner(System.in);
    private final CrewDAO dao = new CrewDAO();
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    public void menu() {
        while (true) {
            System.out.println("\n=== Crew Assignments ===");
            System.out.println("1. Add crew member to deployment");
            System.out.println("2. View crew for deployment");
            System.out.println("3. Remove crew member");
            System.out.println("0. Back");
            String choice = ask("Choose: ");
            switch (choice) {
                case "1" -> addCrew();
                case "2" -> viewCrew();
                case "3" -> removeCrew();
                case "0" -> { return; }
                default  -> System.out.println("Invalid choice.");
            }
        }
    }

    public void addCrew() {
        try {
            Crew crew = new Crew();
            crew.setDepNo(ask("Deployment no. (DEP_NO): "));
            crew.setPerNo(ask("Personnel ID (PER_NO): "));
            crew.setRole(askCrewRole("Assigned Role"));
            crew.setAssigned(LocalDateTime.now().withSecond(0).withNano(0));
            crew.setRemarks(askOptional("Remarks (Enter to skip): "));

            if (dao.insert(crew)) {
                System.out.println("Crew member " + crew.getPerNo() + " added as " + crew.getRole().getDatabaseValue() + ".");
            } else {
                System.out.println("Failed to add crew member.");
            }
        } catch (SQLException e) {
            System.out.println("Validation Error: " + e.getMessage());
        }
    }

    public void viewCrew() {
        String depNo = ask("Deployment no. (DEP_NO): ");
        try {
            List<Crew> list = dao.findByDeployment(depNo);
            if (list.isEmpty()) {
                System.out.println("No crew members assigned to deployment " + depNo + ".");
                return;
            }
            System.out.printf("%-12s %-25s %-12s %-16s %-20s%n",
                    "PER_NO", "NAME", "ROLE", "ASSIGNED", "REMARKS");
            for (Crew c : list) {
                System.out.printf("%-12s %-25s %-12s %-16s %-20s%n",
                        c.getPerNo(),
                        c.getFullName() == null ? "(Unknown)" : c.getFullName(),
                        c.getRole().getDatabaseValue(),
                        c.getAssigned().format(FMT),
                        c.getRemarks() == null ? "(none)" : c.getRemarks());
            }
            System.out.println(list.size() + " crew member(s).");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    public void removeCrew() {
        String depNo = ask("Deployment no.: ");
        String perNo = ask("Personnel ID to remove: ");
        try {
            if (yes("Remove " + perNo + " from deployment " + depNo + "? (y/n): ")) {
                System.out.println(dao.delete(depNo, perNo) ? "Removed." : "Nothing removed.");
            } else {
                System.out.println("Cancelled.");
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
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

    private boolean yes(String label) {
        System.out.print(label);
        return in.nextLine().trim().equalsIgnoreCase("y");
    }

    private CrewRole askCrewRole(String title) {
        while (true) {
            System.out.println(title + ":");
            System.out.println("1. Driver");
            System.out.println("2. Attendant");
            String s = ask("Choose: ");
            if ("1".equals(s)) return CrewRole.DRIVER;
            if ("2".equals(s)) return CrewRole.ATTENDANT;
            System.out.println("Invalid choice. Enter 1 or 2.");
        }
    }
}
