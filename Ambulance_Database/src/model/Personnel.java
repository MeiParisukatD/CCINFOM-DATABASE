
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

import java.time.LocalDate;
import model.enums.JobRole;
import model.enums.StaffStatus;

public class Personnel {
    private String perNo, lastName, firstName, canDrive, canAttnd, baseCode, baseName;
    private JobRole jobRole;
    private StaffStatus staffst;
    private LocalDate regDate;

    public String getPerNo() {
        return this.perNo;
    }

    public void setPerNo(String perNo) {
        this.perNo = perNo;
    }

    public String getLastName() {
        return this.lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFirstName() {
        return this.firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public JobRole getJobRole() {
        return this.jobRole;
    }

    public void setJobRole(JobRole jobRole) {
        this.jobRole = jobRole;
    }

    public String getCanDrive() {
        return this.canDrive;
    }

    public void setCanDrive(String canDrive) {
        this.canDrive = canDrive;
    }

    public String getCanAttnd() {
        return this.canAttnd;
    }

    public void setCanAttnd(String canAttnd) {
        this.canAttnd = canAttnd;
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

    public StaffStatus getStaffst() {
        return this.staffst;
    }

    public void setStaffst(StaffStatus staffst) {
        this.staffst = staffst;
    }

    public LocalDate getRegDate() {
        return this.regDate;
    }

    public void setRegDate(LocalDate regDate) {
        this.regDate = regDate;
    }
>>>>>>> f36f133613825cc2ed91e57f6ee6a7a1cec33c45
}