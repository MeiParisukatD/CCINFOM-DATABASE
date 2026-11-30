/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Enum.java to edit this template
 */
package model.enums;

public enum VehicleStatus {

    OPERATIONAL("Operational"),
    RESTRICTED("Restricted"),
    MAINTENANCE("Maintenance"),
    RETIRED("Retired");

    private final String databaseValue;

    VehicleStatus(String databaseValue) {
        this.databaseValue = databaseValue;
    }

    public String getDatabaseValue() {
        return databaseValue;
    }

    public static VehicleStatus fromDatabase(String value) {
        for (VehicleStatus status : values()) {
            if (status.databaseValue.equals(value)) {
                return status;
            }
        }

        throw new IllegalArgumentException(
            "Unknown vehicle status: " + value
        );
    }
}