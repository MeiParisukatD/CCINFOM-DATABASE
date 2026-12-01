/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package ambulance_database;

import cli.ReportCLI;
import cli.RequestCLI;
import cli.AmbulanceCLI;
import cli.PersonnelCLI;
import cli.ReportThreeCLI;
import cli.ReportTwoCLI;
import cli.ReservationCLI;
import java.util.Scanner;

public class Ambulance_Database {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        RequestCLI requests = new RequestCLI();
        ReservationCLI reservations = new ReservationCLI();
        AmbulanceCLI ambulances = new AmbulanceCLI();
        PersonnelCLI personnel = new PersonnelCLI();
        while (true) {
            System.out.println("\n=== AMBULANCE SYSTEM ===");
            System.out.println("1. Requests");
            System.out.println("2. Reservations");
            System.out.println("3. Ambulances");
            System.out.println("4. Personnel");
            System.out.println("5. Report 1");
            System.out.println("6. Report 2");
            System.out.println("7. Report 3");
            System.out.println("0. Exit");
            System.out.print("Choose: ");
            switch (in.nextLine().trim()) {
                case "1" -> requestMenu(in, requests);
                case "2" -> reservations.menu();
                case "3" -> ambulances.menu();
                case "4" -> personnel.menu();
                case "5" -> new ReportCLI().report1();
                case "6" -> new ReportTwoCLI().menu();
                case "7" -> new ReportThreeCLI().menu();
                case "0" -> { return; }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private static void requestMenu(Scanner in, RequestCLI requests) {
        while (true) {
            System.out.println("\n--- REQUESTS ---");
            System.out.println("1. Create  2. View  3. Search/list  4. Update  5. Delete  0. Back");
            System.out.print("Choose: ");
            switch (in.nextLine().trim()) {
                case "1" -> requests.createRequest();
                case "2" -> requests.viewRequest();
                case "3" -> requests.searchRequests();
                case "4" -> requests.updateRequest();
                case "5" -> requests.deleteRequest();
                case "0" -> { return; }
                default -> System.out.println("Invalid choice.");
            }
        }
    }
}