/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model.enums;

/** Enum representing the assigned crew member role on a deployment
 *  DB ENUM values: 'Driver', 'Attendant'
 */
public enum CrewRole {
    DRIVER("Driver"),
    ATTENDANT("Attendant");
    
    private final String dbValue;
    
    CrewRole(String dbValue){
        this.dbValue = dbValue;
    }
    
    public String getDatabaseValue(){
        return dbValue;
    }
    
    // Maps database string back to Java enum constant
    
    public static CrewRole fromDatabase(String val){
        if(val == null) return null;
        for(CrewRole role : values()){
            if(role.dbValue.equalsIgnoreCase(val.trim())){
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown CrewRole" + val);
    }
    
}
