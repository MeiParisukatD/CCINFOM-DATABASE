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
import model.Deployment;
import model.enums.DeploymentStatus;
import service.ResourceConflictService;

/**
 * Data Access Object (DAO) for managing Deployment records.
 * Follows the DAO pattern demonstrated in AmbulanceDAO.
 */
public class DeploymentDAO {

    /**
     * Auto-generates the next deployment number sequence (e.g., DP-2024-00001).
     * Test sequence IDs (>= 90000) are excluded to prevent collision with seed data.
     */
    private String nextDepNo(Connection c) throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(dep_no, '-', -1) AS UNSIGNED)), 0) "
                + "FROM deployments "
                + "WHERE dep_no REGEXP '^DP-[0-9]{4}-[0-9]{5}$' "
                + "AND CAST(SUBSTRING_INDEX(dep_no, '-', -1) AS UNSIGNED) < 90000";

        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            int nextSeq = rs.getInt(1) + 1;
            int year = java.time.Year.now().getValue();
            return String.format("DP-%d-%05d", year, nextSeq);
        }
    }

    /**
     * Maps a database ResultSet row to a Deployment model object.
     */
    private Deployment mapRow(ResultSet rs) throws SQLException {
        Deployment d = new Deployment();
        d.setDepNo(rs.getString("dep_no"));
        d.setReqNo(rs.getString("req_no"));
        d.setResNo(rs.getString("res_no"));
        d.setAmbNo(rs.getString("amb_no"));
        d.setAssigned(rs.getObject("assigned", LocalDateTime.class));
        d.setPlanEnd(rs.getObject("planend", LocalDateTime.class));
        d.setDepartAt(rs.getObject("departat", LocalDateTime.class));
        d.setArriveAt(rs.getObject("arriveat", LocalDateTime.class));
        d.setDestAt(rs.getObject("destat", LocalDateTime.class));
        d.setClearAt(rs.getObject("clearat", LocalDateTime.class));
        d.setDepStat(DeploymentStatus.fromDatabase(rs.getString("depstat")));
        d.setEndNote(rs.getString("endnote"));
        return d;
    }

    private void setNullableString(PreparedStatement ps, int idx, String val) throws SQLException {
        if (val == null || val.isBlank()) {
            ps.setNull(idx, Types.VARCHAR);
        } else {
            ps.setString(idx, val.trim());
        }
    }

    private void setNullableTimestamp(PreparedStatement ps, int idx, LocalDateTime dt) throws SQLException {
        if (dt == null) {
            ps.setNull(idx, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(idx, Timestamp.valueOf(dt));
        }
    }

    /**
     * CREATE Deployment attempt.
     * Enforces all operational, relational, and conflict validation rules.
     * Uses atomic database transaction (setAutoCommit(false)) to update linked reservation status.
     */
    public boolean insert(Deployment d) throws SQLException {
        boolean auto = (d.getDepNo() == null || d.getDepNo().isBlank());
        String insertSql = "INSERT INTO deployments "
                         + "(dep_no, req_no, res_no, amb_no, assigned, planend, departat, arriveat, destat, clearat, depstat, endnote) "
                         + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";

        for (int attempt = 1; attempt <= 5; attempt++) {
            try (Connection c = DBConnection.getConnection()) {
                c.setAutoCommit(false); // Begin atomic transaction

                try {
                    // 1. Validate Request eligibility
                    String reqKind = checkRequestEligibility(c, d.getReqNo());
                    if (reqKind == null) {
                        throw new SQLException("Request " + d.getReqNo() + " does not exist or is not eligible for deployment.");
                    }

                    // 2. Validate Scheduled vs Emergency rules
                    if ("Scheduled".equalsIgnoreCase(reqKind)) {
                        if (d.getResNo() == null || d.getResNo().isBlank()) {
                            throw new SQLException("Scheduled requests MUST reference a matching reservation.");
                        }
                        // Validate reservation linkage and update reservation status to 'Used'
                        validateAndUpdateReservation(c, d.getResNo(), d.getReqNo(), d.getAmbNo());
                    } else if ("Emergency".equalsIgnoreCase(reqKind)) {
                        if (d.getResNo() != null && !d.getResNo().isBlank()) {
                            throw new SQLException("Emergency requests MUST NOT have a reservation link.");
                        }
                    }

                    // 3. Enforce Single Active Deployment constraint
                    if (hasActiveDeployment(c, d.getReqNo())) {
                        throw new SQLException("Request " + d.getReqNo() + " already has an active deployment attempt.");
                    }

                    // 4. Validate Vehicle Conflict
                    boolean conflict = ResourceConflictService.ambulanceConflict(
                        c, d.getAmbNo(), d.getAssigned(), d.getPlanEnd(), d.getResNo()
                    );
                    if (conflict) {
                        throw new SQLException("Ambulance " + d.getAmbNo() + " has an overlapping commitment during the specified time.");
                    }

                    // 5. Generate ID if needed
                    if (auto) {
                        d.setDepNo(nextDepNo(c));
                    }

                    // 6. Execute Insert (trg_deployments_bi also blocks incomplete/orphan requests)
                    try (PreparedStatement ps = c.prepareStatement(insertSql)) {
                        ps.setString(1, d.getDepNo().trim());
                        ps.setString(2, d.getReqNo().trim());
                        setNullableString(ps, 3, d.getResNo());
                        ps.setString(4, d.getAmbNo().trim());
                        ps.setTimestamp(5, Timestamp.valueOf(d.getAssigned()));
                        ps.setTimestamp(6, Timestamp.valueOf(d.getPlanEnd()));
                        setNullableTimestamp(ps, 7, d.getDepartAt());
                        setNullableTimestamp(ps, 8, d.getArriveAt());
                        setNullableTimestamp(ps, 9, d.getDestAt());
                        setNullableTimestamp(ps, 10, d.getClearAt());
                        ps.setString(11, d.getDepStat().getDatabaseValue());
                        setNullableString(ps, 12, d.getEndNote());

                        int rows = ps.executeUpdate();
                        if (rows == 1) {
                            c.commit(); // Commit transaction on success
                            return true;
                        }
                    }
                } catch (SQLException e) {
                    c.rollback(); // Rollback transaction on failure
                    if (auto && e.getErrorCode() == 1062) {
                        continue; // Retry sequence generation on duplicate key
                    }
                    throw e;
                }
            }
        }
        throw new SQLException("Could not allocate a deployment number. Please try again.");
    }

    private String checkRequestEligibility(Connection c, String reqNo) throws SQLException {
        String sql = "SELECT r.reqtype "
                   + "FROM requests r "
                   + "LEFT JOIN scheduled_requests s ON r.reqtype = 'Scheduled' AND s.req_no = r.req_no "
                   + "LEFT JOIN emergency_requests e ON r.reqtype = 'Emergency' AND e.req_no = r.req_no "
                   + "WHERE r.req_no = ? "
                   + "AND r.reqstat IN ('Pending', 'Accepted', 'InService') "
                   + "AND (s.req_no IS NOT NULL OR e.req_no IS NOT NULL)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, reqNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private boolean hasActiveDeployment(Connection c, String reqNo) throws SQLException {
        String sql = "SELECT COUNT(*) "
                   + "FROM deployments "
                   + "WHERE req_no = ? "
                   + "AND depstat NOT IN ('Completed', 'Aborted')";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, reqNo);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    private void validateAndUpdateReservation(Connection c, String resNo, String reqNo, String ambNo) throws SQLException {
        String sql = "SELECT r.req_no, r.amb_no, r.resstat "
                   + "FROM reservations r "
                   + "JOIN scheduled_requests s ON s.req_no = r.req_no "
                   + "WHERE r.res_no = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, resNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Linked reservation " + resNo + " does not exist or is not for a Scheduled request.");
                }
                if (!rs.getString("req_no").equalsIgnoreCase(reqNo)) {
                    throw new SQLException("Reservation " + resNo + " belongs to request " + rs.getString("req_no") + ", not " + reqNo);
                }
                if (!rs.getString("amb_no").equalsIgnoreCase(ambNo)) {
                    throw new SQLException("Reservation " + resNo + " is for ambulance " + rs.getString("amb_no") + ", not " + ambNo);
                }
                if (!"Reserved".equalsIgnoreCase(rs.getString("resstat"))) {
                    throw new SQLException("Reservation " + resNo + " is not in 'Reserved' state (Current: " + rs.getString("resstat") + ").");
                }
            }
        }
        String updateSql = "UPDATE reservations SET resstat = 'Used' WHERE res_no = ?";
        try (PreparedStatement ps = c.prepareStatement(updateSql)) {
            ps.setString(1, resNo);
            ps.executeUpdate();
        }
    }

    /**
     * READ Deployment by ID.
     */
    public Deployment findById(String depNo) throws SQLException {
        String sql = "SELECT dep_no, req_no, res_no, amb_no, assigned, planend, departat, arriveat, destat, clearat, depstat, endnote "
                   + "FROM deployments "
                   + "WHERE dep_no = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, depNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /**
     * SEARCH / LIST Deployments.
     * Orders results by newest assignment first (assigned DESC), then deployment reference.
     */
    public List<Deployment> search(String depNo, String reqNo, String resNo, String ambNo,
                                   String reqType, DeploymentStatus depStat,
                                   LocalDateTime fromDate, LocalDateTime toDate) throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT d.dep_no, d.req_no, d.res_no, d.amb_no, d.assigned, d.planend, "
          + "       d.departat, d.arriveat, d.destat, d.clearat, d.depstat, d.endnote "
          + "FROM deployments d "
          + "JOIN requests r ON d.req_no = r.req_no WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        if (depNo != null && !depNo.isBlank()) {
            sql.append(" AND d.dep_no LIKE ?");
            params.add("%" + depNo.trim() + "%");
        }
        if (reqNo != null && !reqNo.isBlank()) {
            sql.append(" AND d.req_no LIKE ?");
            params.add("%" + reqNo.trim() + "%");
        }
        if (resNo != null && !resNo.isBlank()) {
            sql.append(" AND d.res_no LIKE ?");
            params.add("%" + resNo.trim() + "%");
        }
        if (ambNo != null && !ambNo.isBlank()) {
            sql.append(" AND d.amb_no LIKE ?");
            params.add("%" + ambNo.trim() + "%");
        }
        if (reqType != null && !reqType.isBlank()) {
            sql.append(" AND r.reqtype = ?");
            params.add(reqType.trim());
        }
        if (depStat != null) {
            sql.append(" AND d.depstat = ?");
            params.add(depStat.getDatabaseValue());
        }
        if (fromDate != null) {
            sql.append(" AND d.assigned >= ?");
            params.add(Timestamp.valueOf(fromDate));
        }
        if (toDate != null) {
            sql.append(" AND d.assigned < ?");
            params.add(Timestamp.valueOf(toDate));
        }

        sql.append(" ORDER BY d.assigned DESC, d.dep_no ASC");

        List<Deployment> out = new ArrayList<>();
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

    /**
     * UPDATE Deployment milestones and status.
     * CRITICAL DB RULE: Milestone timestamps AND status must be updated in the SAME UPDATE statement
     * to comply with MySQL database CHECK constraints.
     * Uses null-safe stale-write guard (<=> operator).
     */
    public boolean updateMilestones(Deployment updated, Deployment original) throws SQLException {
        String sql = "UPDATE deployments SET departat=?, arriveat=?, destat=?, clearat=?, depstat=?, endnote=? "
                + "WHERE dep_no=? "
                + "AND departat<=>? "
                + "AND arriveat<=>? "
                + "AND destat<=>? "
                + "AND clearat<=>? "
                + "AND depstat<=>? "
                + "AND endnote<=>?";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            setNullableTimestamp(ps, 1, updated.getDepartAt());
            setNullableTimestamp(ps, 2, updated.getArriveAt());
            setNullableTimestamp(ps, 3, updated.getDestAt());
            setNullableTimestamp(ps, 4, updated.getClearAt());
            ps.setString(5, updated.getDepStat().getDatabaseValue());
            setNullableString(ps, 6, updated.getEndNote());

            ps.setString(7, updated.getDepNo());
            setNullableTimestamp(ps, 8, original.getDepartAt());
            setNullableTimestamp(ps, 9, original.getArriveAt());
            setNullableTimestamp(ps, 10, original.getDestAt());
            setNullableTimestamp(ps, 11, original.getClearAt());
            ps.setString(12, original.getDepStat().getDatabaseValue());
            setNullableString(ps, 13, original.getEndNote());

            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Counts dependent crew records.
     */
    public int countCrewDependents(String depNo) throws SQLException {
        String sql = "SELECT COUNT(*) "
                   + "FROM crew "
                   + "WHERE dep_no=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, depNo);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /**
     * DELETE Deployment.
     * Permitted ONLY for verified erroneous entries without valid movement or crew history.
     */
    public boolean delete(String depNo) throws SQLException {
        String sql = "DELETE FROM deployments "
                   + "WHERE dep_no=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, depNo);
            return ps.executeUpdate() == 1;
        }
    }
}