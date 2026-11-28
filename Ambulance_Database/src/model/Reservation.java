/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

import java.time.LocalDateTime;

public class Reservation {
    private String resNo, reqNo, ambNo, resStat, remarks;
    private LocalDateTime bookedAt, planFrom, planTo;

    public String getResNo() {
        return resNo;
    }

    public void setResNo(String resNo) {
        this.resNo = resNo;
    }

    public String getReqNo() {
        return reqNo;
    }

    public void setReqNo(String reqNo) {
        this.reqNo = reqNo;
    }

    public String getAmbNo() {
        return ambNo;
    }

    public void setAmbNo(String ambNo) {
        this.ambNo = ambNo;
    }

    public String getResStat() {
        return resStat;
    }

    public void setResStat(String resStat) {
        this.resStat = resStat;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public LocalDateTime getBookedAt() {
        return bookedAt;
    }

    public void setBookedAt(LocalDateTime bookedAt) {
        this.bookedAt = bookedAt;
    }

    public LocalDateTime getPlanFrom() {
        return planFrom;
    }

    public void setPlanFrom(LocalDateTime planFrom) {
        this.planFrom = planFrom;
    }

    public LocalDateTime getPlanTo() {
        return planTo;
    }

    public void setPlanTo(LocalDateTime planTo) {
        this.planTo = planTo;
    }
}