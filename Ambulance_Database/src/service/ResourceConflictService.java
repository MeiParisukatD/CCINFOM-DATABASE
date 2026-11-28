/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package service;

import java.sql.*;
import java.time.LocalDateTime;

/**
 * TEMPORARY version written by Person A so reservations can be tested.
 * Person C owns the real one. Keep this method signature the same.
 */
public class ResourceConflictService {

    private static final String FOREVER = "CAST('9999-12-31 00:00:00' AS DATETIME)";
    public static boolean ambulanceConflict(Connection c, String ambNo,
            LocalDateTime from, LocalDateTime to, String excludeResNo) throws SQLException {
        String s1 =
            "SELECT COUNT(*) FROM reservations r LEFT JOIN deployments d ON d.res_no = r.res_no "
          + "WHERE r.amb_no = ? AND r.resstat IN ('Reserved','Used') AND r.res_no <> ? "
          + "AND LEAST(r.planfrom, COALESCE(d.assigned, r.planfrom)) < ? "
          + "AND GREATEST(r.planto, CASE WHEN d.res_no IS NULL THEN r.planto "
          + "                            ELSE COALESCE(d.clearat, " + FOREVER + ") END) > ?";

        String s2 =
            "SELECT COUNT(*) FROM deployments "
          + "WHERE amb_no = ? AND res_no IS NULL "
          + "AND assigned < ? AND COALESCE(clearat, " + FOREVER + ") > ?";

        try (PreparedStatement ps = c.prepareStatement(s1)) {
            ps.setString(1, ambNo);
            ps.setString(2, excludeResNo == null ? "" : excludeResNo);
            ps.setTimestamp(3, Timestamp.valueOf(to));
            ps.setTimestamp(4, Timestamp.valueOf(from));
            try (ResultSet rs = ps.executeQuery()) { rs.next(); if (rs.getInt(1) > 0) return true; }
        }
        try (PreparedStatement ps = c.prepareStatement(s2)) {
            ps.setString(1, ambNo);
            ps.setTimestamp(2, Timestamp.valueOf(to));
            ps.setTimestamp(3, Timestamp.valueOf(from));
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1) > 0; }
        }
    }
}