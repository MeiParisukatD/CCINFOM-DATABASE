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
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import model.Ambulance;
import model.enums.VehicleStatus;

public class AmbulanceDAO {
    
    // Next ambulance number = highest existing sequence + 1, e.g. AM-011.
    // Sequences of 900 and above (manual test records) are ignored.
    private String nextAmbNo(Connection c) throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(amb_no,'-',-1) AS UNSIGNED)),0) "
                   + "FROM ambulances WHERE amb_no REGEXP '^AM-[0-9]{3,}$' "
                   + "AND CAST(SUBSTRING_INDEX(amb_no,'-',-1) AS UNSIGNED) < 900";
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return String.format("AM-%03d", rs.getInt(1) + 1);
        }
    }

    private Ambulance mapRow(ResultSet rs) throws SQLException {
        Ambulance a = new Ambulance();
        a.setAmbNo(rs.getString("amb_no"));
        a.setPlateNo(rs.getString("plate_no"));
        a.setUnitName(rs.getString("unitname"));
        a.setBaseCode(rs.getString("basecode"));
        a.setBaseName(rs.getString("basename"));
        a.setCapacity(rs.getInt("capacity"));
        a.setVehStat(VehicleStatus.fromDatabase(rs.getString("vehstat")));
        a.setRegDate(rs.getObject("regdate", LocalDate.class));
        return a;
    }

    private void setNullableString(PreparedStatement ps, int idx, String val) throws SQLException {
        if (val == null || val.isBlank()) {
            ps.setNull(idx, Types.VARCHAR);
        } else {
            ps.setString(idx, val.trim());
        }
    }

    // CREATE (generates amb_no if null; ignores >= 900 test numbers and retries on duplicate key)
    public boolean insert(Ambulance a) throws SQLException {
        boolean auto = (a.getAmbNo() == null || a.getAmbNo().isBlank());
        String sql = "INSERT INTO ambulances (amb_no, plate_no, unitname, basecode, basename, capacity, vehstat, regdate) "
                   + "VALUES (?,?,?,?,?,?,?,?)";

        for (int attempt = 1; attempt <= 5; attempt++) {
            try (Connection c = DBConnection.getConnection()) {
                if (auto) {
                    a.setAmbNo(nextAmbNo(c));
                }
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, a.getAmbNo().trim());
                    setNullableString(ps, 2, a.getPlateNo());
                    ps.setString(3, a.getUnitName().trim());
                    ps.setString(4, a.getBaseCode().trim());
                    ps.setString(5, a.getBaseName().trim());
                    ps.setInt(6, a.getCapacity());
                    ps.setString(7, a.getVehStat().getDatabaseValue());
                    ps.setObject(8, a.getRegDate());
                    return ps.executeUpdate() == 1;
                } catch (SQLException e) {
                    if (auto && e.getErrorCode() == 1062) {
                        continue;
                    }
                    throw e;
                }
            }
        }
        throw new SQLException("Could not allocate an ambulance number. Please try again.");
    }

    // READ
    public Ambulance findById(String ambNo) throws SQLException {
        String sql = "SELECT amb_no, plate_no, unitname, basecode, basename, capacity, vehstat, regdate "
                   + "FROM ambulances WHERE amb_no = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ambNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    // Bases currently known from seeded/existing rows: {basecode, basename}
    public List<String[]> bases() throws SQLException {
        List<String[]> out = new ArrayList<>();
        String sql = "SELECT basecode, MIN(basename) FROM ambulances GROUP BY basecode ORDER BY basecode";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new String[]{rs.getString(1), rs.getString(2)});
            }
        }
        return out;
    }

    // SEARCH / LIST
    public List<Ambulance> search(String ambNo, String unitName, String plateNo,
                                  String baseCode, VehicleStatus vehStat) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT amb_no, plate_no, unitname, basecode, basename, capacity, vehstat, regdate "
              + "FROM ambulances WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (ambNo != null && !ambNo.isBlank()) {
            sql.append(" AND amb_no LIKE ?");
            params.add("%" + ambNo.trim() + "%");
        }
        if (unitName != null && !unitName.isBlank()) {
            sql.append(" AND unitname LIKE ?");
            params.add("%" + unitName.trim() + "%");
        }
        if (plateNo != null && !plateNo.isBlank()) {
            sql.append(" AND plate_no LIKE ?");
            params.add("%" + plateNo.trim() + "%");
        }
        if (baseCode != null && !baseCode.isBlank()) {
            sql.append(" AND basecode = ?");
            params.add(baseCode.trim());
        }
        if (vehStat != null) {
            sql.append(" AND vehstat = ?");
            params.add(vehStat.getDatabaseValue());
        }

        sql.append(" ORDER BY basecode, amb_no");

        List<Ambulance> out = new ArrayList<>();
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
    public boolean update(Ambulance updated, Ambulance original) throws SQLException {
        String sql = "UPDATE ambulances SET plate_no=?, unitname=?, basecode=?, basename=?, "
                   + "capacity=?, vehstat=?, regdate=? "
                   + "WHERE amb_no=? AND plate_no<=>? AND unitname<=>? AND basecode<=>? "
                   + "AND basename<=>? AND capacity<=>? AND vehstat<=>? AND regdate<=>?";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            setNullableString(ps, 1, updated.getPlateNo());
            ps.setString(2, updated.getUnitName().trim());
            ps.setString(3, updated.getBaseCode().trim());
            ps.setString(4, updated.getBaseName().trim());
            ps.setInt(5, updated.getCapacity());
            ps.setString(6, updated.getVehStat().getDatabaseValue());
            ps.setObject(7, updated.getRegDate());

            ps.setString(8, updated.getAmbNo());
            ps.setString(9, original.getPlateNo());
            ps.setString(10, original.getUnitName());
            ps.setString(11, original.getBaseCode());
            ps.setString(12, original.getBaseName());
            ps.setInt(13, original.getCapacity());
            ps.setString(14, original.getVehStat().getDatabaseValue());
            ps.setObject(15, original.getRegDate());

            return ps.executeUpdate() == 1;
        }
    }

    // DEPENDENCY & DELETE HELPERS
    public int countDependents(String ambNo) throws SQLException {
        String sql = "SELECT (SELECT COUNT(*) FROM reservations WHERE amb_no=?) "
                   + "     + (SELECT COUNT(*) FROM deployments  WHERE amb_no=?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ambNo);
            ps.setString(2, ambNo);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public boolean delete(String ambNo) throws SQLException {
        String sql = "DELETE FROM ambulances WHERE amb_no=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ambNo);
            return ps.executeUpdate() == 1;
        }
    }
}