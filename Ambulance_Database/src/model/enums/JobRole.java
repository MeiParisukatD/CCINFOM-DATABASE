/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Enum.java to edit this template
 */
package model.enums;

public enum JobRole {

    DRIVER("Driver"),
    TRANSPORT_ATTENDANT("TransportAttendant"),
    COORDINATOR("Coordinator"),
    SUPPORT_STAFF("SupportStaff");

    private final String databaseValue;

    JobRole(String databaseValue) {
        this.databaseValue = databaseValue;
    }

    public String getDatabaseValue() {
        return databaseValue;
    }

    public static JobRole fromDatabase(String value) {

        for (JobRole role : values()) {
            if (role.databaseValue.equals(value)) {
                return role;
            }
        }

        throw new IllegalArgumentException(
            "Unknown job role: " + value
        );
    }
}