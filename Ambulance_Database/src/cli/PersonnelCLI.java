/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cli;

import dao.PersonnelDAO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;
import model.Personnel;
import model.enums.JobRole;
import model.enums.StaffStatus;

public class PersonnelCLI {
    private final Scanner in = new Scanner(System.in);
    private final PersonnelDAO dao = new PersonnelDAO();

    // MENU
    public void menu() {
        while (true) {
            System.out.println("\n=== Personnel ===");
            System.out.println("1. Add personnel");
            System.out.println("2. View personnel");
            System.out.println("3. Search / list personnel");
            System.out.println("4. Update personnel");
            System.out.println("5. Delete personnel");
            System.out.println("0. Back");

            String choice = ask("Choose: ");
            switch (choice) {
                case "1" -> createPersonnel();
                case "2" -> viewPersonnel();
                case "3" -> searchPersonnel();
                case "4" -> updatePersonnel();
                case "5" -> deletePersonnel();
                case "0" -> { return; }
                default  -> System.out.println("Invalid choice.");
            }
        }
    }

    // CREATE
    public void createPersonnel() {
        try {
            System.out.println("\nThe personnel number is assigned automatically when you save.");
            Personnel p = new Personnel();
            p.setLastName(ask("Last name: "));
            p.setFirstName(ask("First name: "));
            p.setJobRole(askJobRole("Job role"));
            p.setCanDrive(askFlag("Can drive? (Y/N): "));
            p.setCanAttnd(askFlag("Can attend? (Y/N): "));
            String[] base = askBase();
            p.setBaseCode(base[0]);
            p.setBaseName(base[1]);
            p.setStaffst(askStaffStatus("Status"));
            p.setRegDate(askRegDate());

            System.out.println("\n--- Please check ---");
            printPersonnel(p);
            if (!yes("Save this personnel record? (y/n): ")) {
                System.out.println("Not saved.");
                return;
            }

            System.out.println(dao.insert(p) ? "Saved as " + p.getPerNo() + "." : "Nothing saved.");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // READ
    public void viewPersonnel() {
        String no = ask("Personnel no.: ");
        try {
            Personnel p = dao.findById(no);
            if (p == null) {
                System.out.println("No personnel with that number.");
                return;
            }
            printPersonnel(p);
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private void printPersonnel(Personnel p) {
        System.out.println("Personnel no. : " + (p.getPerNo() == null ? "(assigned on save)" : p.getPerNo()));
        System.out.println("Name          : " + p.getLastName() + ", " + p.getFirstName());
        System.out.println("Job role      : " + (p.getJobRole() == null ? "(none)" : p.getJobRole().getDatabaseValue()));
        System.out.println("Permissions   : Drive=" + p.getCanDrive() + "  Attend=" + p.getCanAttnd());
        System.out.println("Base          : " + p.getBaseCode() + " - " + p.getBaseName());
        System.out.println("Status        : " + (p.getStaffst() == null ? "(none)" : p.getStaffst().getDatabaseValue()));
        System.out.println("Registered    : " + (p.getRegDate() == null ? "(none)" : p.getRegDate()));
    }

    // SEARCH / LIST
    public void searchPersonnel() {
        System.out.println("Leave a filter blank to skip it.");
        String perNo          = askOptional("Personnel no.: ");
        String name           = askOptional("Name contains: ");
        JobRole jobRole       = askOptionalJobRole("Job role");
        String baseCode       = askOptional("Base code: ");
        StaffStatus staffStat = askOptionalStaffStatus("Status");
        String canDrive       = askOptionalFlag("Can drive? (Y/N, Enter to skip): ");
        String canAttnd       = askOptionalFlag("Can attend? (Y/N, Enter to skip): ");

        try {
            List<Personnel> list = dao.search(perNo, name, jobRole, baseCode, staffStat, canDrive, canAttnd);
            if (list.isEmpty()) {
                System.out.println("No personnel match those filters.");
                return;
            }
            System.out.printf("%-10s %-24s %-16s %-10s %-20s %-6s %-6s %-13s%n",
                    "PER_NO", "NAME", "ROLE", "BASE", "BASE_NAME", "DRIVE", "ATTND", "STATUS");
            for (Personnel p : list) {
                String fullName = p.getLastName() + ", " + p.getFirstName();
                System.out.printf("%-10s %-24s %-16s %-10s %-20s %-6s %-6s %-13s%n",
                        p.getPerNo(),
                        cut(fullName, 24),
                        cut(p.getJobRole().getDatabaseValue(), 16),
                        cut(p.getBaseCode(), 10),
                        cut(p.getBaseName(), 20),
                        p.getCanDrive(),
                        p.getCanAttnd(),
                        p.getStaffst().getDatabaseValue());
            }
            System.out.println(list.size() + " result(s).");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "~";
    }

    // UPDATE
    public void updatePersonnel() {
        String no = ask("Personnel no. to update: ");
        try {
            Personnel p = dao.findById(no);
            if (p == null) {
                System.out.println("No personnel with that number.");
                return;
            }
            Personnel original = dao.findById(no);
            printPersonnel(p);
            System.out.println("\nPress Enter to keep the current value.");

            p.setLastName(keep("Last name", p.getLastName()));
            p.setFirstName(keep("First name", p.getFirstName()));

            JobRole newRole = askOptionalJobRole("New job role");
            if (newRole != null) {
                p.setJobRole(newRole);
            }

            p.setCanDrive(keepFlag("Can drive (Y/N)", p.getCanDrive()));
            p.setCanAttnd(keepFlag("Can attend (Y/N)", p.getCanAttnd()));

            if (yes("Change base? (y/n, Enter = no): ")) {
                String[] base = askBase();
                p.setBaseCode(base[0]);
                p.setBaseName(base[1]);
            }

            StaffStatus newStatus = askOptionalStaffStatus("New status");
            if (newStatus != null) {
                p.setStaffst(newStatus);
            }

            p.setRegDate(keepRegDate("Registered date", p.getRegDate()));

            if (dao.update(p, original)) {
                System.out.println("Updated.");
            } else {
                System.out.println("Not saved: this personnel record was changed or removed by someone else "
                        + "after you opened it. Open it again and redo your change.");
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private String keep(String label, String current) {
        System.out.print(label + " [" + (current == null ? "(none)" : current) + "]: ");
        String s = in.nextLine().trim();
        return s.isEmpty() ? current : s;
    }


    private LocalDate keepRegDate(String label, LocalDate current) {
        while (true) {
            System.out.print(label + " [" + (current == null ? "(none)" : current) + "]: ");
            String s = in.nextLine().trim();
            if (s.isEmpty()) return current;
            try {
                LocalDate d = LocalDate.parse(s);
                if (d.isAfter(LocalDate.now())) {
                    System.out.println("Registration date cannot be in the future.");
                    continue;
                }
                return d;
            } catch (Exception e) {
                System.out.println("Use yyyy-MM-dd.");
            }
        }
    }

    // DELETE
    public void deletePersonnel() {
        String no = ask("Personnel no. to delete: ");
        try {
            if (dao.findById(no) == null) {
                System.out.println("No personnel with that number.");
                return;
            }
            if (dao.countDependents(no) > 0) {
                System.out.println("Cannot delete: they are assigned to crew records. Update their status instead.");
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

    // GUIDED INPUT
    private String normalizeFlag(String input) {
        if (input.equalsIgnoreCase("Y") || input.equalsIgnoreCase("Yes")) return "Yes";
        if (input.equalsIgnoreCase("N") || input.equalsIgnoreCase("No"))  return "No";
        return null;
    }

    private String askFlag(String label) {
        while (true) {
            String flag = normalizeFlag(ask(label));
            if (flag != null) return flag;
            System.out.println("Enter Yes or No.");
        }
    }

    private String askOptionalFlag(String label) {
        while (true) {
            String s = askOptional(label);
            if (s == null) return null;
            String flag = normalizeFlag(s);
            if (flag != null) return flag;
            System.out.println("Enter Yes or No.");
        }
    }

private String keepFlag(String label, String current) {
        while (true) {
            System.out.print(label + " [" + current + "]: ");
            String s = in.nextLine().trim();
            if (s.isEmpty()) return current;
            String flag = normalizeFlag(s);
            if (flag != null) return flag;
            System.out.println("Enter Yes or No.");
        }
    }

    private LocalDate askRegDate() {
        LocalDate today = LocalDate.now();
        while (true) {
            String s = askOptional("Registered date (Enter = today " + today + ", or yyyy-MM-dd): ");
            if (s == null) return today;
            try {
                LocalDate d = LocalDate.parse(s);
                if (d.isAfter(LocalDate.now())) {
                    System.out.println("Registration date cannot be in the future.");
                    continue;
                }
                return d;
            } catch (Exception e) {
                System.out.println("Use yyyy-MM-dd.");
            }
        }
    }

    // Pick from known bases across personnel & ambulances so a base code never gets two different names
    private String[] askBase() throws SQLException {
        List<String[]> list = dao.bases();
        while (true) {
            System.out.println("Base:");
            for (int i = 0; i < list.size(); i++) {
                System.out.println("  " + (i + 1) + ". " + list.get(i)[0] + " - " + list.get(i)[1]);
            }
            int other = list.size() + 1;
            System.out.println("  " + other + ". New base (enter code and name)");
            int n = askNumber("Choose: ", 1, other);
            if (n < other) return list.get(n - 1);

            String code = ask("New base code: ");
            String existing = null;
            for (String[] b : list) {
                if (b[0].equalsIgnoreCase(code)) {
                    existing = b[0] + " - " + b[1];
                }
            }
            if (existing != null) {
                System.out.println("That code already exists (" + existing + "). Choose it from the list.");
                continue;
            }
            return new String[]{code, ask("New base name: ")};
        }
    }

    // HELPERS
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

    private int askNumber(String label, int min, int max) {
        while (true) {
            try {
                int n = Integer.parseInt(ask(label));
                if (n >= min && n <= max) return n;
            } catch (NumberFormatException ignored) {}
            System.out.println("Enter a number from " + min + " to " + max + ".");
        }
    }

    private JobRole askJobRole(String title) {
        JobRole[] values = JobRole.values();
        while (true) {
            System.out.println(title + ":");
            for (int i = 0; i < values.length; i++) {
                System.out.println((i + 1) + ". " + values[i].getDatabaseValue());
            }
            try {
                int n = Integer.parseInt(ask("Choose: "));
                if (n >= 1 && n <= values.length) return values[n - 1];
            } catch (NumberFormatException ignored) {}
            System.out.println("Invalid choice.");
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

    private StaffStatus askStaffStatus(String title) {
        StaffStatus[] values = StaffStatus.values();
        while (true) {
            System.out.println(title + ":");
            for (int i = 0; i < values.length; i++) {
                System.out.println((i + 1) + ". " + values[i].getDatabaseValue());
            }
            try {
                int n = Integer.parseInt(ask("Choose: "));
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
}