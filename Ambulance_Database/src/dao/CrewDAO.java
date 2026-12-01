/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import db.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import model.Crew;
import model.enums.CrewRole;
import service.ResourceConflictService;

/**
 * Data Access Object (DAO) for managing Crew participation records on deployments.
 * Uses composite primary key (dep_no, per_no).
 */
public class CrewDAO {

    private Crew mapRow(ResultSet rs) throws SQLException {
        Crew crew = new Crew();
        crew.setDepNo(rs.getString("dep_no"));
        crew.setPerNo(rs.getString("per_no"));
        
        crew.setRole(CrewRole.fromDatabase(rs.getString("role")));
        crew.setAssigned(rs.getObject("assigned", LocalDateTime.class));
        crew.setRemarks(rs.getString("remarks"));
        
        try {
            String last = rs.getString("lastname");
            String frst = rs.getString("frstname");
            if (last != null && frst != null) {
                crew.setFullName(frst + " " + last);
            }
        } catch (SQLException ignored) {}
        return crew;
    }

    private void setNullableString(PreparedStatement ps, int idx, String val) throws SQLException {
        if (val == null || val.isBlank()) {
            ps.setNull(idx, Types.VARCHAR);
        } else {
            ps.setString(idx, val.trim());
        }
    }

    /**
     * ADD Crew member to a deployment.
     * Enforces all staffing eligibility and conflict rules.
     */
    public boolean insert(Crew crew) throws SQLException {
        String sql = "INSERT INTO crew (dep_no, per_no, role, assigned, remarks) "
                + "VALUES (?,?,?,?,?)";

        try (Connection c = DBConnection.getConnection()) {
            // 1. Check Deployment exists and get its planned interval
            LocalDateTime[] depTimes = getDeploymentInterval(c, crew.getDepNo());
            if (depTimes == null) {
                throw new SQLException("Deployment " + crew.getDepNo() + " does not exist.");
            }

            // 2. Check Personnel eligibility flags (CANDRIVE / CANATTND, not JOBROLE alone)
            validatePersonnelEligibility(c, crew.getPerNo(), crew.getRole());

            // 3. Check person does not occupy both roles in same deployment (composite PK / single-role rule)
            if (isPersonInDeployment(c, crew.getDepNo(), crew.getPerNo())) {
                throw new SQLException("Personnel " + crew.getPerNo() + " is already assigned to deployment " + crew.getDepNo() + ".");
            }

            // 4. Check no overlapping personnel commitment
            boolean conflict = ResourceConflictService.personnelConflict(
                c, crew.getPerNo(), depTimes[0], depTimes[1], crew.getDepNo()
            );
            if (conflict) {
                throw new SQLException("Personnel " + crew.getPerNo() + " has an overlapping deployment commitment.");
            }

            // 5. Insert
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, crew.getDepNo().trim());
                ps.setString(2, crew.getPerNo().trim());
                ps.setString(3, crew.getRole().getDatabaseValue());
                ps.setTimestamp(4, Timestamp.valueOf(crew.getAssigned()));
                setNullableString(ps, 5, crew.getRemarks());

                return ps.executeUpdate() == 1;
            }
        }
    }

    private LocalDateTime[] getDeploymentInterval(Connection c, String depNo) throws SQLException {
        String sql = "SELECT assigned, planend "
                + "FROM deployments "
                + "WHERE dep_no = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, depNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new LocalDateTime[]{
                        rs.getObject("assigned", LocalDateTime.class),
                        rs.getObject("planend", LocalDateTime.class)
                    };
                }
                return null;
            }
        }
    }

    private void validatePersonnelEligibility(Connection c, String perNo, CrewRole role) throws SQLException {
        String sql = "SELECT candrive, canattnd, staffst FROM personnel "
                + "WHERE per_no = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, perNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Personnel " + perNo + " does not exist.");
                }
                String staffSt = rs.getString("staffst");
                if ("Inactive".equalsIgnoreCase(staffSt)) {
                    throw new SQLException("Personnel " + perNo + " is marked Inactive.");
                }

                if (role == CrewRole.DRIVER && !"Yes".equalsIgnoreCase(rs.getString("candrive"))) {
                    throw new SQLException("Personnel " + perNo + " does NOT have driver permission (CANDRIVE = 'No').");
                }
                if (role == CrewRole.ATTENDANT && !"Yes".equalsIgnoreCase(rs.getString("canattnd"))) {
                    throw new SQLException("Personnel " + perNo + " does NOT have attendant permission (CANATTND = 'No').");
                }
            }
        }
    }

    private boolean isPersonInDeployment(Connection c, String depNo, String perNo) throws SQLException {
        String sql = "SELECT COUNT(*) "
                + "FROM crew "
                + "WHERE dep_no = ? "
                + "AND per_no = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, depNo);
            ps.setString(2, perNo);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    /**
     * BEFORE DEPARTURE STAFFING CHECK:
     * Validates that the deployment has EXACTLY ONE authorized driver and AT LEAST ONE eligible attendant.
     */
    public boolean validateStaffingBeforeDeparture(Connection c, String depNo) throws SQLException {
        String sql = "SELECT c.role, p.candrive, p.canattnd "
                   + "FROM crew c JOIN personnel p ON c.per_no = p.per_no "
                   + "WHERE c.dep_no = ?";

        int driverCount = 0;
        int attendantCount = 0;

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, depNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String role = rs.getString("role");
                    String canDrive = rs.getString("candrive");
                    String canAttnd = rs.getString("canattnd");

                    if ("Driver".equalsIgnoreCase(role) && "Yes".equalsIgnoreCase(canDrive)) {
                        driverCount++;
                    }
                    if ("Attendant".equalsIgnoreCase(role) && "Yes".equalsIgnoreCase(canAttnd)) {
                        attendantCount++;
                    }
                }
            }
        }

        if (driverCount != 1) {
            throw new SQLException("Departure rejected: Deployment must have EXACTLY ONE authorized driver present (found: " + driverCount + ").");
        }
        if (attendantCount < 1) {
            throw new SQLException("Departure rejected: Deployment must have AT LEAST ONE eligible attendant present (found: " + attendantCount + ").");
        }
        return true;
    }

    /**
     * READ Crew for a specific deployment.
     * Ordered by role (Driver first, then Attendant), then personnel ID.
     */
    public List<Crew> findByDeployment(String depNo) throws SQLException {
        String sql = "SELECT c.dep_no, c.per_no, c.role, c.assigned, c.remarks, p.lastname, p.frstname "
                + "FROM crew c JOIN personnel p ON c.per_no = p.per_no "
                + "WHERE c.dep_no = ? "
                + "ORDER BY c.role ASC, c.per_no ASC";

        List<Crew> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, depNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(mapRow(rs));
                }
            }
        }
        return out;
    }

    /**
     * UPDATE Crew assignment with null-safe stale-write guard (<=>).
     */
    public boolean update(Crew updated, Crew original) throws SQLException {
        String sql = "UPDATE crew SET role=?, remarks=? "
                + "WHERE dep_no=? "
                + "AND per_no=? "
                + "AND role<=>? "
                + "AND remarks<=>?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, updated.getRole().getDatabaseValue());
            setNullableString(ps, 2, updated.getRemarks());

            ps.setString(3, updated.getDepNo());
            ps.setString(4, updated.getPerNo());
            ps.setString(5, original.getRole().getDatabaseValue());
            setNullableString(ps, 6, original.getRemarks());

            return ps.executeUpdate() == 1;
        }
    }

    /**
     * REMOVE Crew assignment.
     */
    public boolean delete(String depNo, String perNo) throws SQLException {
        String sql = "DELETE "
                + "FROM crew "
                + "WHERE dep_no=? "
                + "AND per_no=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, depNo);
            ps.setString(2, perNo);
            return ps.executeUpdate() == 1;
        }
    }
}