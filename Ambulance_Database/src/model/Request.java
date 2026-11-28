/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

import java.time.LocalDateTime;

public class Request {

    public String getReqNo() {
        return reqNo;
    }

    public void setReqNo(String reqNo) {
        this.reqNo = reqNo;
    }

    public String getReqType() {
        return reqType;
    }

    public void setReqType(String reqType) {
        this.reqType = reqType;
    }

    public String getCaller() {
        return caller;
    }

    public void setCaller(String caller) {
        this.caller = caller;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPatRef() {
        return patRef;
    }

    public void setPatRef(String patRef) {
        this.patRef = patRef;
    }

    public String getPickup() {
        return pickup;
    }

    public void setPickup(String pickup) {
        this.pickup = pickup;
    }

    public String getDest() {
        return dest;
    }

    public void setDest(String dest) {
        this.dest = dest;
    }

    public String getBrgyCode() {
        return brgyCode;
    }

    public void setBrgyCode(String brgyCode) {
        this.brgyCode = brgyCode;
    }

    public String getBrgyName() {
        return brgyName;
    }

    public void setBrgyName(String brgyName) {
        this.brgyName = brgyName;
    }

    public String getReqStat() {
        return reqStat;
    }

    public void setReqStat(String reqStat) {
        this.reqStat = reqStat;
    }

    public String getApptRef() {
        return apptRef;
    }

    public void setApptRef(String apptRef) {
        this.apptRef = apptRef;
    }

    public String getIncdType() {
        return incdType;
    }

    public void setIncdType(String incdType) {
        this.incdType = incdType;
    }

    public String getCallRef() {
        return callRef;
    }

    public void setCallRef(String callRef) {
        this.callRef = callRef;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public LocalDateTime getReceived() {
        return received;
    }

    public void setReceived(LocalDateTime received) {
        this.received = received;
    }

    public LocalDateTime getApptAt() {
        return apptAt;
    }

    public void setApptAt(LocalDateTime apptAt) {
        this.apptAt = apptAt;
    }
    private String reqNo, reqType, caller, phone, patRef, pickup, dest;
    private String brgyCode, brgyName, reqStat, apptRef, incdType, callRef, remarks;
    private LocalDateTime received, apptAt;
}
