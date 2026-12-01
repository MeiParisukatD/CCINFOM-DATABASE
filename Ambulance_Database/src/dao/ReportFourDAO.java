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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import model.ReportFour;

/**
 * Data Access Object (DAO) for generating Report 4:
 * Deployment Attempts by Request Kind and Current State.
 */
public class ReportFourDAO {

    /**
     * Generates Report 4 summarizing deployment attempt activity.
     * 
     * RULES IMPLEMENTED:
     * 1. Date Range: Filtered on deployment assignment timestamp (d.assigned).
     * 2. Barangay JOIN: Joins requests to barangays table (Redesign Option A).
     * 3. Aggregation: Counts deployment attempts, distinct requests, and distinct ambulances.
     * 4. Aborted attempts are counted as separate attempts.
     * 5. Distinct-request counts must NOT be added together across state groups!
     * 6. Ordering: attempt_count DESC, reqtype ASC, depstat ASC.
     */
    public List<ReportFour> generateReportFour(LocalDateTime startDate, LocalDateTime endDate,
                                           String reqType, String depStat,
                                           String brgyCode, String ambNo,
                                           Integer minAttempts) throws SQLException {

        StringBuilder sql = new StringBuilder(
            "SELECT r.reqtype, d.depstat, "
          + "       COUNT(d.dep_no) AS attempt_count, "
          + "       COUNT(DISTINCT d.req_no) AS distinct_req_count, "
          + "       COUNT(DISTINCT d.amb_no) AS distinct_amb_count "
          + "FROM deployments d "
          + "JOIN requests r ON d.req_no = r.req_no "
          + "LEFT JOIN barangays b ON r.brgycode = b.brgycode "
          + "WHERE d.assigned >= ?"
          + "AND d.assigned < ?"
        );

        List<Object> params = new ArrayList<>();
        params.add(Timestamp.valueOf(startDate));
        params.add(Timestamp.valueOf(endDate));

        if (reqType != null && !reqType.isBlank()) {
            sql.append(" AND r.reqtype = ?");
            params.add(reqType.trim());
        }
        if (depStat != null && !depStat.isBlank()) {
            sql.append(" AND d.depstat = ?");
            params.add(depStat.trim());
        }
        if (brgyCode != null && !brgyCode.isBlank()) {
            sql.append(" AND r.brgycode = ?");
            params.add(brgyCode.trim());
        }
        if (ambNo != null && !ambNo.isBlank()) {
            sql.append(" AND d.amb_no = ?");
            params.add(ambNo.trim());
        }

        sql.append(" GROUP BY r.reqtype, d.depstat");

        if (minAttempts != null && minAttempts > 0) {
            sql.append(" HAVING COUNT(d.dep_no) >= ?");
            params.add(minAttempts);
        }

        sql.append(" ORDER BY attempt_count DESC, r.reqtype ASC, d.depstat ASC");

        List<ReportFour> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReportFour row = new ReportFour();
                    row.setReqType(rs.getString("reqtype"));
                    row.setDepStat(rs.getString("depstat"));
                    row.setAttemptCount(rs.getInt("attempt_count"));
                    row.setDistinctReqCount(rs.getInt("distinct_req_count"));
                    row.setDistinctAmbCount(rs.getInt("distinct_amb_count"));
                    out.add(row);
                }
            }
        }
        return out;
    }
}