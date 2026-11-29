/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

import java.time.LocalDate;
import model.enums.VehicleStatus;

public class Ambulance {
    private String ambNo, plateNo, unitName, baseCode, baseName;
    private VehicleStatus vehStat;
    private int capacity;
    private LocalDate regDate;

    public String getAmbNo() {
        return this.ambNo;
    }

    public void setAmbNo(String ambNo) {
        this.ambNo = ambNo;
    }

    public String getPlateNo() {
        return this.plateNo;
    }

    public void setPlateNo(String plateNo) {
        this.plateNo = plateNo;
    }

    public String getUnitName() {
        return this.unitName;
    }

    public void setUnitName(String unitName) {
        this.unitName = unitName;
    }

    public String getBaseCode() {
        return this.baseCode;
    }

    public void setBaseCode(String baseCode) {
        this.baseCode = baseCode;
    }

    public String getBaseName() {
        return this.baseName;
    }

    public void setBaseName(String baseName) {
        this.baseName = baseName;
    }

    public int getCapacity() {
        return this.capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public VehicleStatus getVehStat() {
        return this.vehStat;
    }

    public void setVehStat(VehicleStatus vehStat) {
        this.vehStat = vehStat;
    }

    public LocalDate getRegDate() {
        return this.regDate;
    }

    public void setRegDate(LocalDate regDate) {
        this.regDate = regDate;
    }
}