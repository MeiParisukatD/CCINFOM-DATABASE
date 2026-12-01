
/* Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

import java.time.LocalDateTime;
import model.enums.CrewRole;

/**
 * Model class representing personnel participation on a deployment.
 * Corresponds to the 'crew' database table with composite PK (dep_no, per_no).
 */
public class Crew {
    private String depNo;               // PK, FK: deployments table
    private String perNo;               // PK, FK: personnel table
    
    private CrewRole role;              // Role: 'Driver' or 'Attendant'
    private LocalDateTime assigned;     // Assignment timestamp
    private String remarks;             // Operational remarks

    // Display helper field (populated via JOIN in queries)
    private String fullName;

    public String getDepNo() { return depNo; }
    public void setDepNo(String depNo) { this.depNo = depNo; }

    public String getPerNo() { return perNo; }
    public void setPerNo(String perNo) { this.perNo = perNo; }

    
    public CrewRole getRole() { return role; }
    public void setRole(CrewRole role) { this.role = role; }

    public LocalDateTime getAssigned() { return assigned; }
    public void setAssigned(LocalDateTime assigned) { this.assigned = assigned; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
}
