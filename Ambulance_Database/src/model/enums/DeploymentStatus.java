/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model.enums;

/** Enum representing the operational state of a deployment attempt.
 * Matches database ENUM values: 'Assigned', 'EnRoute', 'AtPickup', 'Completed', 'Aborted'
 */

public enum DeploymentStatus{
    ASSIGNED("Assigned"),
    EN_ROUTE("EnRoute"),
    AT_PICKUP("AtPickup"),
    COMPLETED("Completed"),
    ABORTED("Aborted");
    
    private final String dbValue;
    
    DeploymentStatus(String dbValue){
        this.dbValue = dbValue;
    }
    
    public String getDatabaseValue(){
        return dbValue;
    }
    
    // Maps database string back to Java enum constant
    
    public static DeploymentStatus fromDatabase(String val){
        if(val == null) return null;
        for(DeploymentStatus status : values()){
            if(status.dbValue.equalsIgnoreCase(val.trim())){
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown DeploymentStatus" + val);
    }
}