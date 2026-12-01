/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import db.DBConnection;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import model.enums.DeploymentStatus;
import model.enums.VehicleStatus;

public class ReportTwoDAO {
    public record ParticipationRow(
            String ambNo,
            String unitName,
            String baseCode,
            String baseName,
            VehicleStatus vehStat,
            int attemptCount,
            int distinctRequestCount,
            LocalDateTime firstAssignment,
            LocalDateTime lastAssignment
    ) {}

    public List<ParticipationRow> deploymentParticipationReport(
            LocalDate regEndInclusive,
            LocalDate assignedFromInclusive,
            LocalDate assignedToInclusive,
            String ambNo,
            String baseCode,
            VehicleStatus vehStat,
            DeploymentStatus depStat,
            int minAttemptCount
    ) throws SQLException {
        if (regEndInclusive == null || assignedFromInclusive == null || assignedToInclusive == null) {
            throw new IllegalArgumentException("Date bounds must not be null.");
        }
        if (assignedFromInclusive.isAfter(assignedToInclusive)) {
            throw new IllegalArgumentException("Start date cannot follow end date.");
        }
        if (minAttemptCount < 0) {
            throw new IllegalArgumentException("Minimum attempt count must be a non-negative whole number.");
        }

        StringBuilder sql = new StringBuilder(
                "SELECT a.amb_no, a.unitname, a.basecode, a.basename, a.vehstat, "
              + "       COUNT(d.dep_no) AS attempt_count, "
              + "       COUNT(DISTINCT d.req_no) AS distinct_req_count, "
              + "       MIN(d.assigned) AS first_assigned, "
              + "       MAX(d.assigned) AS last_assigned "
              + "FROM v_ambulances a "
              + "LEFT JOIN deployments d ON d.amb_no = a.amb_no "
              + "  AND d.assigned >= ? AND d.assigned < ?");

        List<Object> params = new ArrayList<>();
        params.add(Timestamp.valueOf(assignedFromInclusive.atStartOfDay()));
        params.add(Timestamp.valueOf(assignedToInclusive.plusDays(1).atStartOfDay()));

        if (depStat != null) {
            sql.append(" AND d.depstat = ?");
            params.add(depStat.getDatabaseValue());
        }

        sql.append(" WHERE a.regdate <= ?");
        params.add(Date.valueOf(regEndInclusive));

        if (ambNo != null && !ambNo.isBlank()) {
            sql.append(" AND a.amb_no = ?");
            params.add(ambNo.trim());
        }
        if (baseCode != null && !baseCode.isBlank()) {
            sql.append(" AND a.basecode = ?");
            params.add(baseCode.trim());
        }
        if (vehStat != null) {
            sql.append(" AND a.vehstat = ?");
            params.add(vehStat.getDatabaseValue());
        }

        sql.append(" GROUP BY a.amb_no, a.unitname, a.basecode, a.basename, a.vehstat "
                 + "HAVING COUNT(d.dep_no) >= ? "
                 + "ORDER BY attempt_count DESC, a.amb_no");
        params.add(minAttemptCount);

        List<ParticipationRow> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp firstTs = rs.getTimestamp("first_assigned");
                    Timestamp lastTs = rs.getTimestamp("last_assigned");
                    out.add(new ParticipationRow(
                            rs.getString("amb_no"),
                            rs.getString("unitname"),
                            rs.getString("basecode"),
                            rs.getString("basename"),
                            VehicleStatus.fromDatabase(rs.getString("vehstat")),
                            rs.getInt("attempt_count"),
                            rs.getInt("distinct_req_count"),
                            firstTs == null ? null : firstTs.toLocalDateTime(),
                            lastTs == null ? null : lastTs.toLocalDateTime()
                    ));
                }
            }
        }
        return out;
    }
}