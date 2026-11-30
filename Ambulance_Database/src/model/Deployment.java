/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;
import java.time.LocalDateTime;
import model.enums.DeploymentStatus;

/** Model class representing an operational deployment attempt under a request [4, 5].
 *  Corresponds to the 'deployments' table.
*/

public class Deployment {
    private String depNo;               // PK: DP-YYYY-XXXXX
    private String reqNo;               // FK: requests table
    private String resNo;               // FK: reservations table (NULL for emergency requests)
    private String amboNo;              // FK: ambulances table
    
    private LocalDateTime assigned;     // Assigment
    private LocalDateTime planEnd;      // Estimated End
    private LocalDateTime departAt;     // Departure
    private LocalDateTime arriveAt;     // Pickup Arrival
    private LocalDateTime destAt;       // Destination Arrival
    private LocalDateTime clearAt;      // Clearance
    
    private DeploymentStatus depStat;   // DeploymentStatus ENUM
    private String endNote;             // Operational Note - required for aborted deployments
    
    
    // getters and setters
    public String getDepNo(){ return depNo; }
    public void setDepNo(String depNo) { this.depNo = depNo;}
    
    public String getReqNo(){ return reqNo; }
    public void setReqNo(String reqNo) { this.reqNo = reqNo;}
    
    public String getResNo(){ return resNo; }
    public void setResNo(String resNo) { this.resNo = resNo;}
    
    public String getAmboNo(){ return amboNo; }
    public void setAmboNo(String amboNo) { this.amboNo = amboNo;}
    
    /**/
    
    public LocalDateTime getAssigned(){ return assigned; }
    public void setAssigned(LocalDateTime assigned) { this.assigned = assigned;}
    
    public LocalDateTime getPlanEnd(){ return planEnd; }
    public void setPlanEnd(LocalDateTime planEnd) { this.planEnd = planEnd;}
    
    public LocalDateTime getDepartAt(){ return departAt; }
    public void setDepartAt(LocalDateTime departAt) { this.departAt = departAt;}
    
    public LocalDateTime ArriveAt(){ return arriveAt; }
    public void setArriveAt(LocalDateTime arriveAt) { this.arriveAt = arriveAt;}
    
    public LocalDateTime getdestAt(){ return destAt; }
    public void setDestAt(LocalDateTime destAt) { this.destAt = destAt; }
    
    public LocalDateTime getClearAt(){ return clearAt; }
    public void setClearAt(LocalDateTime clearAt) { this.clearAt = clearAt;}
    
    /**/
    
    public DeploymentStatus getDepStat(){ return depStat; }
    public void setDepStat(DeploymentStatus depStat) { this.depStat = depStat; }
    
    public String getEndNote(){ return endNote; }
    public void getEndNote(String endNote) { this.endNote = endNote;}
    
}
