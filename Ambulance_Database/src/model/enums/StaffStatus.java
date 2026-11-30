/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Enum.java to edit this template
 */
package model.enums;

public enum StaffStatus {

    ACTIVE("Active"),
    UNAVAILABLE("Unavailable"),
    INACTIVE("Inactive");

    private final String databaseValue;

    StaffStatus(String databaseValue) {
        this.databaseValue = databaseValue;
    }

    public String getDatabaseValue() {
        return databaseValue;
    }

    public static StaffStatus fromDatabase(String value) {

        for (StaffStatus status : values()) {
            if (status.databaseValue.equals(value)) {
                return status;
            }
        }

        throw new IllegalArgumentException(
            "Unknown staff status: " + value
        );
    }
}