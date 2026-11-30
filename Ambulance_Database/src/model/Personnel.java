package model;
import java.time.LocalDate;

public class Personnel{

	private String perNo, lastName, firstName;
	private String jobRole, canDrive, canAttend;
	private String baseCode, baseName, staffst;
	private LocalDate regDate;
	
	public String getPerNo(){ return perNo; }
    public void setPerNo(String perNo){ this.perNo = perNo; }

    public String getLastName(){ return lastName; }
    public void setLastName(String lastName){ this.lastName = lastName; }

    public String getFirstName(){ return firstName; }
    public void setFirstName(String firstName){ this.firstName = firstName; }

    public String getJobRole(){ return jobRole; }
    public void setJobRole(String jobRole){ this.jobRole = jobRole; }

    public String getCanDrive(){ return canDrive; }
    public void setCanDrive(String canDrive){ this.canDrive = canDrive; }

    public String getCanAttend(){ return canAttend; }
    public void setCanAttend(String canAttend){ this.canAttend = canAttend; }

    public String getBaseCode(){ return baseCode; }
    public void setBaseCode(String baseCode){ this.baseCode = baseCode; }

    public String getBaseName(){ return baseName; }
    public void setBaseName(String baseName){ this.baseName = baseName; }

    public String getStaffSt(){ return staffSt; }
    public void setStaffSt(String staffSt){ this.staffSt = staffSt; }

    public LocalDate getRegDate() { return regDate; }
    public void setRegDate(LocalDate regDate){ this.regDate = regDate; }
}