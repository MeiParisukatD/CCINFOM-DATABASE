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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import model.Personnel;
import model.enums.JobRole;
import model.enums.StaffStatus;

public class PersonnelDAO {

    // Next personnel number = highest existing sequence + 1, e.g. PS-0003.
    // Sequences of 9000 and above (manual test records) are ignored.
    private String nextPerNo(Connection c) throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(per_no,'-',-1) AS UNSIGNED)),0) "
                   + "FROM personnel WHERE per_no REGEXP '^PS-[0-9]{4,}$' "
                   + "AND CAST(SUBSTRING_INDEX(per_no,'-',-1) AS UNSIGNED) < 9000";
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return String.format("PS-%04d", rs.getInt(1) + 1);
        }
    }

    private Personnel mapRow(ResultSet rs) throws SQLException {
        Personnel p = new Personnel();
        p.setPerNo(rs.getString("per_no"));
        p.setLastName(rs.getString("lastname"));
        p.setFirstName(rs.getString("frstname"));
        p.setJobRole(JobRole.fromDatabase(rs.getString("jobrole")));
        p.setCanDrive(rs.getString("candrive"));
        p.setCanAttnd(rs.getString("canattnd"));
        p.setBaseCode(rs.getString("basecode"));
        p.setBaseName(rs.getString("basename"));
        p.setStaffst(StaffStatus.fromDatabase(rs.getString("staffst")));
        p.setRegDate(rs.getObject("regdate", LocalDate.class));
        return p;
    }

    // CREATE (generates per_no if null/blank; ignores >= 9000 test numbers and retries on duplicate key)
    public boolean insert(Personnel p) throws SQLException {
        boolean auto = (p.getPerNo() == null || p.getPerNo().isBlank());
        String sql = "INSERT INTO personnel "
                   + "(per_no, lastname, frstname, jobrole, candrive, canattnd, basecode, basename, staffst, regdate) "
                   + "VALUES (?,?,?,?,?,?,?,?,?,?)";

        for (int attempt = 1; attempt <= 5; attempt++) {
            try (Connection c = DBConnection.getConnection()) {
                if (auto) {
                    p.setPerNo(nextPerNo(c));
                }
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, p.getPerNo().trim());
                    ps.setString(2, p.getLastName().trim());
                    ps.setString(3, p.getFirstName().trim());
                    ps.setString(4, p.getJobRole().getDatabaseValue());
                    ps.setString(5, p.getCanDrive().trim());
                    ps.setString(6, p.getCanAttnd().trim());
                    ps.setString(7, p.getBaseCode().trim());
                    ps.setString(8, p.getBaseName().trim());
                    ps.setString(9, p.getStaffst().getDatabaseValue());
                    ps.setObject(10, p.getRegDate());
                    return ps.executeUpdate() == 1;
                } catch (SQLException e) {
                    if (auto && e.getErrorCode() == 1062) {
                        continue;
                    }
                    throw e;
                }
            }
        }
        throw new SQLException("Could not allocate a personnel number. Please try again.");
    }

    // READ
    public Personnel findById(String perNo) throws SQLException {
        String sql = "SELECT per_no, lastname, frstname, jobrole, candrive, canattnd, "
                   + "basecode, basename, staffst, regdate "
                   + "FROM personnel WHERE per_no = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, perNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    // Bases currently known across personnel & ambulances: {basecode, basename}
    public List<String[]> bases() throws SQLException {
        List<String[]> out = new ArrayList<>();
        String sql = "SELECT basecode, MIN(basename) FROM ("
                   + "  SELECT basecode, basename FROM personnel "
                   + "  UNION ALL "
                   + "  SELECT basecode, basename FROM ambulances"
                   + ") b GROUP BY basecode ORDER BY basecode";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new String[]{rs.getString(1), rs.getString(2)});
            }
        }
        return out;
    }

    // SEARCH / LIST (Member 3: staff ref, name, job, base, current state, and permission flags)
    public List<Personnel> search(String perNo, String name, JobRole jobRole,
                                  String baseCode, StaffStatus staffStat,
                                  String canDrive, String canAttnd) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT per_no, lastname, frstname, jobrole, candrive, canattnd, "
              + "basecode, basename, staffst, regdate "
              + "FROM personnel WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (perNo != null && !perNo.isBlank()) {
            sql.append(" AND per_no LIKE ?");
            params.add("%" + perNo.trim() + "%");
        }
        if (name != null && !name.isBlank()) {
            sql.append(" AND (lastname LIKE ? OR frstname LIKE ?)");
            String pattern = "%" + name.trim() + "%";
            params.add(pattern);
            params.add(pattern);
        }
        if (jobRole != null) {
            sql.append(" AND jobrole = ?");
            params.add(jobRole.getDatabaseValue());
        }
        if (baseCode != null && !baseCode.isBlank()) {
            sql.append(" AND basecode = ?");
            params.add(baseCode.trim());
        }
        if (staffStat != null) {
            sql.append(" AND staffst = ?");
            params.add(staffStat.getDatabaseValue());
        }
        if (canDrive != null && !canDrive.isBlank()) {
            sql.append(" AND candrive = ?");
            params.add(canDrive.trim());
        }
        if (canAttnd != null && !canAttnd.isBlank()) {
            sql.append(" AND canattnd = ?");
            params.add(canAttnd.trim());
        }

        sql.append(" ORDER BY lastname, frstname, per_no");

        List<Personnel> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(mapRow(rs));
                }
            }
        }
        return out;
    }

    // UPDATE with null-safe stale-write guard (<=>)
    public boolean update(Personnel updated, Personnel original) throws SQLException {
        String sql = "UPDATE personnel SET lastname=?, frstname=?, jobrole=?, candrive=?, "
                   + "canattnd=?, basecode=?, basename=?, staffst=?, regdate=? "
                   + "WHERE per_no=? AND lastname<=>? AND frstname<=>? AND jobrole<=>? "
                   + "AND candrive<=>? AND canattnd<=>? AND basecode<=>? "
                   + "AND basename<=>? AND staffst<=>? AND regdate<=>?";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            // New values
            ps.setString(1, updated.getLastName().trim());
            ps.setString(2, updated.getFirstName().trim());
            ps.setString(3, updated.getJobRole().getDatabaseValue());
            ps.setString(4, updated.getCanDrive().trim());
            ps.setString(5, updated.getCanAttnd().trim());
            ps.setString(6, updated.getBaseCode().trim());
            ps.setString(7, updated.getBaseName().trim());
            ps.setString(8, updated.getStaffst().getDatabaseValue());
            ps.setObject(9, updated.getRegDate());

            // Identity + Stale-write snapshot guard
            ps.setString(10, updated.getPerNo());
            ps.setString(11, original.getLastName());
            ps.setString(12, original.getFirstName());
            ps.setString(13, original.getJobRole().getDatabaseValue());
            ps.setString(14, original.getCanDrive());
            ps.setString(15, original.getCanAttnd());
            ps.setString(16, original.getBaseCode());
            ps.setString(17, original.getBaseName());
            ps.setString(18, original.getStaffst().getDatabaseValue());
            ps.setObject(19, original.getRegDate());

            return ps.executeUpdate() == 1;
        }
    }

    // DEPENDENCY & DELETE HELPERS
    public int countDependents(String perNo) throws SQLException {
        String sql = "SELECT COUNT(*) FROM crew WHERE per_no = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, perNo);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public boolean delete(String perNo) throws SQLException {
        String sql = "DELETE FROM personnel WHERE per_no = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, perNo);
            return ps.executeUpdate() == 1;
        }
    }
}