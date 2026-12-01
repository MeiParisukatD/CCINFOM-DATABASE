/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 * Data Transfer Object (DTO) for Report 4 results.
 * Summarizes deployment attempts by request kind and deployment state.
 */
public class ReportFour {
    private String reqType;         // Request Kind: 'Scheduled' or 'Emergency'
    private String depStat;         // Deployment State: 'Assigned', 'EnRoute', etc.
    
    private int attemptCount;       // Count of Total deployment attempts
    private int distinctReqCount;   // Count of distinct requests
    private int distinctAmbCount;   // Count of distinct ambulances

    
    public String getReqType() { return reqType; }
    public void setReqType(String reqType) { this.reqType = reqType; }

    public String getDepStat() { return depStat; }
    public void setDepStat(String depStat) { this.depStat = depStat; }

    
    public int getAttemptCount() { return attemptCount; }
    public void setAttemptCount(int attemptCount) { this.attemptCount = attemptCount; }

    public int getDistinctReqCount() { return distinctReqCount; }
    public void setDistinctReqCount(int distinctReqCount) { this.distinctReqCount = distinctReqCount; }

    public int getDistinctAmbCount() { return distinctAmbCount; }
    public void setDistinctAmbCount(int distinctAmbCount) { this.distinctAmbCount = distinctAmbCount; }
}
