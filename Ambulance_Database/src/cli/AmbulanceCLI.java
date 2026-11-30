/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package cli;

import dao.AmbulanceDAO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;
import model.Ambulance;
import model.enums.VehicleStatus;

public class AmbulanceCLI {
    private final Scanner in = new Scanner(System.in);
    private final AmbulanceDAO dao = new AmbulanceDAO();

    public void menu() {
            while (true) {
                System.out.println("\n=== Ambulances ===");
                System.out.println("1. Add ambulance");
                System.out.println("2. View ambulance");
                System.out.println("3. Search / list ambulances");
                System.out.println("4. Update ambulance");
                System.out.println("5. Delete ambulance");
                System.out.println("0. Back");

                String choice = ask("Choose: ");
                switch (choice) {
                    case "1" -> createAmbulance();
                    case "2" -> viewAmbulance();
                    case "3" -> searchAmbulances();
                    case "4" -> updateAmbulance();
                    case "5" -> deleteAmbulance();
                    case "0" -> { return; }
                    default  -> System.out.println("Invalid choice.");
                }
            }
        }
    
    
    // CREATE
    public void createAmbulance() {
        try {
            System.out.println("\nThe ambulance number is assigned automatically when you save.");
            Ambulance a = new Ambulance();
            a.setUnitName(ask("Unit name: "));
            a.setPlateNo(askOptional("Plate no. (Enter to skip): "));
            String[] base = askBase();
            a.setBaseCode(base[0]);
            a.setBaseName(base[1]);
            a.setCapacity(askPositiveInt("Capacity: "));
            a.setVehStat(askVehicleStatus("Status"));
            a.setRegDate(askRegDate());

            System.out.println("\n--- Please check ---");
            printAmbulance(a);
            if (!yes("Save this ambulance? (y/n): ")) {
                System.out.println("Not saved.");
                return;
            }

            System.out.println(dao.insert(a) ? "Saved as " + a.getAmbNo() + "." : "Nothing saved.");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // READ
    public void viewAmbulance() {
        String no = ask("Ambulance no.: ");
        try {
            Ambulance a = dao.findById(no);
            if (a == null) {
                System.out.println("No ambulance with that number.");
                return;
            }
            printAmbulance(a);
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private void printAmbulance(Ambulance a) {
        System.out.println("Ambulance no. : " + (a.getAmbNo() == null ? "(assigned on save)" : a.getAmbNo()));
        System.out.println("Unit name     : " + a.getUnitName());
        System.out.println("Plate no.     : " + nz(a.getPlateNo()));
        System.out.println("Base          : " + a.getBaseCode() + " - " + a.getBaseName());
        System.out.println("Capacity      : " + a.getCapacity());
        System.out.println("Status        : " + (a.getVehStat() == null ? "(none)" : a.getVehStat().getDatabaseValue()));
        System.out.println("Registered    : " + (a.getRegDate() == null ? "(none)" : a.getRegDate()));
    }

    private String nz(String s) {
        return s == null ? "(none)" : s;
    }

    // SEARCH / LIST
    public void searchAmbulances() {
        System.out.println("Leave a filter blank to skip it.");
        String ambNo    = askOptional("Ambulance no.: ");
        String unitName = askOptional("Unit name contains: ");
        String plateNo  = askOptional("Plate no. contains: ");
        String baseCode = askOptional("Base code: ");
        VehicleStatus status = askOptionalVehicleStatus("Status");

        try {
            List<Ambulance> list = dao.search(ambNo, unitName, plateNo, baseCode, status);
            if (list.isEmpty()) {
                System.out.println("No ambulances match those filters.");
                return;
            }
            System.out.printf("%-10s %-20s %-12s %-10s %-22s %-8s %-13s %-12s%n",
                    "AMB_NO", "UNIT_NAME", "PLATE_NO", "BASE", "BASE_NAME", "CAP", "STATUS", "REG_DATE");
            for (Ambulance a : list) {
                System.out.printf("%-10s %-20s %-12s %-10s %-22s %-8d %-13s %-12s%n",
                        a.getAmbNo(),
                        cut(a.getUnitName(), 20),
                        cut(nz(a.getPlateNo()), 12),
                        cut(a.getBaseCode(), 10),
                        cut(a.getBaseName(), 22),
                        a.getCapacity(),
                        a.getVehStat().getDatabaseValue(),
                        a.getRegDate() == null ? "(none)" : a.getRegDate().toString());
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
    public void updateAmbulance() {
        String no = ask("Ambulance no. to update: ");
        try {
            Ambulance a = dao.findById(no);
            if (a == null) {
                System.out.println("No ambulance with that number.");
                return;
            }
            Ambulance original = dao.findById(no);
            printAmbulance(a);
            System.out.println("\nPress Enter to keep the current value.");

            a.setUnitName(keep("Unit name", a.getUnitName()));
            a.setPlateNo(keepNullable("Plate no.", a.getPlateNo()));
            if (yes("Change base? (y/n, Enter = no): ")) {
                String[] base = askBase();
                a.setBaseCode(base[0]);
                a.setBaseName(base[1]);
            }
            a.setCapacity(keepPositiveInt("Capacity", a.getCapacity()));

            VehicleStatus newStatus = askOptionalVehicleStatus("New status");
            if (newStatus != null) {
                a.setVehStat(newStatus);
            }

            a.setRegDate(keepRegDate("Registered date", a.getRegDate()));

            if (dao.update(a, original)) {
                System.out.println("Updated.");
            } else {
                System.out.println("Not saved: this ambulance was changed or removed by someone else "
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

    private String keepNullable(String label, String current) {
        System.out.print(label + " [" + (current == null ? "(none)" : current) + "] ('-' to clear): ");
        String s = in.nextLine().trim();
        if (s.isEmpty()) return current;
        if (s.equals("-")) return null;
        return s;
    }

    private int keepPositiveInt(String label, int current) {
        while (true) {
            System.out.print(label + " [" + current + "]: ");
            String s = in.nextLine().trim();
            if (s.isEmpty()) return current;
            try {
                int n = Integer.parseInt(s);
                if (n > 0) return n;
            } catch (NumberFormatException ignored) {}
            System.out.println("Enter a positive whole number.");
        }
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
    public void deleteAmbulance() {
        String no = ask("Ambulance no. to delete: ");
        try {
            if (dao.findById(no) == null) {
                System.out.println("No ambulance with that number.");
                return;
            }
            if (dao.countDependents(no) > 0) {
                System.out.println("Cannot delete: it has reservations or deployments. Mark it Retired instead.");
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

    // Pick from known bases in the database so a base code never gets two different names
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

    private int askPositiveInt(String label) {
        while (true) {
            try {
                int n = Integer.parseInt(ask(label));
                if (n > 0) return n;
            } catch (NumberFormatException ignored) {}
            System.out.println("Enter a positive whole number.");
        }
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

    private VehicleStatus askVehicleStatus(String title) {
        VehicleStatus[] values = VehicleStatus.values();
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
}