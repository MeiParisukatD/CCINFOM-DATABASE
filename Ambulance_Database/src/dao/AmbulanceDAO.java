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

    // CREATE
    public boolean insert(Ambulance a) throws SQLException {
        boolean auto = (a.getAmbNo() == null || a.getAmbNo().isBlank());
        String sql = "INSERT INTO ambulances (amb_no, plate_no, unitname, basecode, capacity, vehstat, regdate) "
                   + "VALUES (?,?,?,?,?,?,?)";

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
                    ps.setInt(5, a.getCapacity());
                    ps.setString(6, a.getVehStat().getDatabaseValue());
                    ps.setObject(7, a.getRegDate());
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
                   + "FROM v_ambulances WHERE amb_no = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ambNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<String[]> bases() throws SQLException {
        List<String[]> out = new ArrayList<>();
        String sql = "SELECT basecode, basename FROM bases ORDER BY basecode";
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
              + "FROM v_ambulances WHERE 1=1");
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

    // UPDATE
    public boolean update(Ambulance updated, Ambulance original) throws SQLException {
        String sql = "UPDATE ambulances SET plate_no=?, unitname=?, basecode=?, "
                   + "capacity=?, vehstat=?, regdate=? "
                   + "WHERE amb_no=? AND plate_no<=>? AND unitname<=>? AND basecode<=>? "
                   + "AND capacity<=>? AND vehstat<=>? AND regdate<=>?";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            setNullableString(ps, 1, updated.getPlateNo());
            ps.setString(2, updated.getUnitName().trim());
            ps.setString(3, updated.getBaseCode().trim());
            ps.setInt(4, updated.getCapacity());
            ps.setString(5, updated.getVehStat().getDatabaseValue());
            ps.setObject(6, updated.getRegDate());

            ps.setString(7, updated.getAmbNo());
            ps.setString(8, original.getPlateNo());
            ps.setString(9, original.getUnitName());
            ps.setString(10, original.getBaseCode());
            ps.setInt(11, original.getCapacity());
            ps.setString(12, original.getVehStat().getDatabaseValue());
            ps.setObject(13, original.getRegDate());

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