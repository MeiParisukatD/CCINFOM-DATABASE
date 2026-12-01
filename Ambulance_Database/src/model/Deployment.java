package model;

import java.time.LocalDateTime;
import model.enums.DeploymentStatus;

/**
 * Model class representing an actual operational deployment attempt under a request.
 * Corresponds to the 'deployments' database table.
 */
public class Deployment {
    private String depNo;       // PK: DP-YYYY-XXXXX
    private String reqNo;       // FK: requests table
    private String resNo;       // FK: reservations table (NULL for emergency requests)
    private String ambNo;       // FK: ambulances table
    
    private LocalDateTime assigned;   // Assignment timestamp
    private LocalDateTime planEnd;    // Estimated end timestamp
    private LocalDateTime departAt;   // Departure timestamp
    private LocalDateTime arriveAt;   // Pickup arrival timestamp
    private LocalDateTime destAt;     // Destination arrival timestamp
    private LocalDateTime clearAt;    // Clearance timestamp
    
    private DeploymentStatus depStat; // Deployment status ENUM
    private String endNote;     // Explanation for completed/aborted deployment

    
    public String getDepNo() { return depNo; }
    public void setDepNo(String depNo) { this.depNo = depNo; }

    public String getReqNo() { return reqNo; }
    public void setReqNo(String reqNo) { this.reqNo = reqNo; }

    public String getResNo() { return resNo; }
    public void setResNo(String resNo) { this.resNo = resNo; }

    public String getAmbNo() { return ambNo; }
    public void setAmbNo(String ambNo) { this.ambNo = ambNo; }

    
    public LocalDateTime getAssigned() { return assigned; }
    public void setAssigned(LocalDateTime assigned) { this.assigned = assigned; }

    public LocalDateTime getPlanEnd() { return planEnd; }
    public void setPlanEnd(LocalDateTime planEnd) { this.planEnd = planEnd; }

    public LocalDateTime getDepartAt() { return departAt; }
    public void setDepartAt(LocalDateTime departAt) { this.departAt = departAt; }

    public LocalDateTime getArriveAt() { return arriveAt; }
    public void setArriveAt(LocalDateTime arriveAt) { this.arriveAt = arriveAt; }

    public LocalDateTime getDestAt() { return destAt; }
    public void setDestAt(LocalDateTime destAt) { this.destAt = destAt; }

    public LocalDateTime getClearAt() { return clearAt; }
    public void setClearAt(LocalDateTime clearAt) { this.clearAt = clearAt; }

    
    public DeploymentStatus getDepStat() { return depStat; }
    public void setDepStat(DeploymentStatus depStat) { this.depStat = depStat; }

    public String getEndNote() { return endNote; }
    public void setEndNote(String endNote) { this.endNote = endNote; }
}
