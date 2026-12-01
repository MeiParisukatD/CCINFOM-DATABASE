/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

import java.time.LocalDateTime;
import model.enums.CrewRole;

/** Model class representing personnel participation on a deployment
 * Corresponds to the 'crew' table with composite Primary Key (dep_no, per_no).
 */
public class Crew {
    private String depNo;                  // Composite PK/FK to deploymments.dep_no
    private String perNo;                 // Composite PK/FK to personnel.per_no
    
    private CrewRole role;                 // Driver or Attendant
    private LocalDateTime assigned;        // Timestamp assigned to crew
    private String remarks;                // Optional additional notes
    
    // Display Helper
    private String fullName;
    
    public Crew(){}
    
    public Crew(String depNo, String perNo, CrewRole role, LocalDateTime assigned, String remarks){
        this.depNo = depNo;
        this.perNo = perNo;
        this.role = role;
        this.assigned = assigned;
        this.remarks = remarks;
    }
    
    // Getters & Setters
    public String getDepNo(){ return depNo; }
    public void setDepNo(String depNo){ this.depNo = depNo; }
    
    public String getPerNo(){ return perNo; }
    public void setPerNo(String perNo){ this.perNo = perNo; }
    
    /**/
    
    public CrewRole getRole(){ return role; }
    public void setRole(CrewRole role){ this.role = role; }
    
    public LocalDateTime getAssigned(){ return assigned; }
    public void setAssiged(LocalDateTime assigned){ this.assigned = assigned; }
    
    public String getRemarks(){ return remarks; }
    public void setRemarks(String remarks){ this.remarks =remarks; }
    
    public String getFullName(){ return fullName;}
    public void setFullName(String fullName){ this.fullName = fullName;}
    
}
