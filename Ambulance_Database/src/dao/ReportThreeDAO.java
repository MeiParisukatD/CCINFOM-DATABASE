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
import model.enums.CrewRole;
import model.enums.JobRole;
import model.enums.StaffStatus;

public class ReportThreeDAO {

    public record ParticipationRow(
            String perNo,
            String lastName,
            String firstName,
            JobRole jobRole,
            String baseCode,
            String baseName,
            StaffStatus staffStat,
            int assignmentCount,
            int distinctRequestCount,
            LocalDateTime firstAssigned,
            LocalDateTime lastAssigned
    ) {}

    public List<ParticipationRow> deploymentParticipationReport(
            LocalDate regEndInclusive,
            LocalDate assignedFromInclusive,
            LocalDate assignedToInclusive,
            String perNo,
            String baseCode,
            JobRole jobRole,
            StaffStatus staffStat,
            CrewRole assignedRole,
            int minAssignmentCount
    ) throws SQLException {
        if (regEndInclusive == null || assignedFromInclusive == null || assignedToInclusive == null) {
            throw new IllegalArgumentException("Date bounds must not be null.");
        }
        if (assignedFromInclusive.isAfter(assignedToInclusive)) {
            throw new IllegalArgumentException("Start date cannot follow end date.");
        }
        if (minAssignmentCount < 0) {
            throw new IllegalArgumentException("Minimum assignment count must be a non-negative whole number.");
        }

        StringBuilder sql = new StringBuilder(
                "SELECT p.per_no, p.lastname, p.frstname, p.jobrole, p.basecode, b.basename, p.staffst, "
              + "       COUNT(c.dep_no) AS assignment_count, "
              + "       COUNT(DISTINCT d.req_no) AS distinct_req_count, "
              + "       MIN(c.assigned) AS first_assigned, "
              + "       MAX(c.assigned) AS last_assigned "
              + "FROM personnel p "
              + "LEFT JOIN bases b ON b.basecode = p.basecode "
              + "LEFT JOIN crew c ON c.per_no = p.per_no "
              + "  AND c.assigned >= ? AND c.assigned < ?");

        List<Object> params = new ArrayList<>();
        params.add(Timestamp.valueOf(assignedFromInclusive.atStartOfDay()));
        params.add(Timestamp.valueOf(assignedToInclusive.plusDays(1).atStartOfDay()));

        if (assignedRole != null) {
            sql.append(" AND c.role = ?");
            params.add(assignedRole.getDatabaseValue());
        }

        sql.append(" LEFT JOIN deployments d ON d.dep_no = c.dep_no"
                 + " WHERE p.regdate <= ?");
        params.add(Date.valueOf(regEndInclusive));

        if (perNo != null && !perNo.isBlank()) {
            sql.append(" AND p.per_no = ?");
            params.add(perNo.trim());
        }
        if (baseCode != null && !baseCode.isBlank()) {
            sql.append(" AND p.basecode = ?");
            params.add(baseCode.trim());
        }
        if (jobRole != null) {
            sql.append(" AND p.jobrole = ?");
            params.add(jobRole.getDatabaseValue());
        }
        if (staffStat != null) {
            sql.append(" AND p.staffst = ?");
            params.add(staffStat.getDatabaseValue());
        }

        sql.append(" GROUP BY p.per_no, p.lastname, p.frstname, p.jobrole, p.basecode, b.basename, p.staffst "
                 + "HAVING COUNT(c.dep_no) >= ? "
                 + "ORDER BY assignment_count DESC, p.per_no");
        params.add(minAssignmentCount);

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
                            rs.getString("per_no"),
                            rs.getString("lastname"),
                            rs.getString("frstname"),
                            JobRole.fromDatabase(rs.getString("jobrole")),
                            rs.getString("basecode"),
                            rs.getString("basename"),
                            StaffStatus.fromDatabase(rs.getString("staffst")),
                            rs.getInt("assignment_count"),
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