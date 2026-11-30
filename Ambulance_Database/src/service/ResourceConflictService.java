/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package service;

import java.sql.*;
import java.time.LocalDateTime;

/**
 * Changes Made from Person A's temporary implementation:
 * 
 * 1. **Single Query with `UNION ALL` (Performance & Atomicity)**:
   * Temporary: Executes two separate database queries (`s1` for scheduled reservations and `s2` for emergency deployments).
   * Revised: Combines linked reservations/deployments and unlinked emergency deployments into a single `UNION ALL` query, cutting database network round-trips in half.
   * 
   * 2. **Safe `NULL` Exclusion Handling (`excludeResNo`)**:
   * Temporary: r.res_no <> ?` passing `excludeResNo == null ? "" : excludeResNo`. When creating a brand-new reservation (where `excludeResNo` is `null`), comparing against `""` relies on string matching assumptions.
   * Revised: Uses `(? IS NULL OR r.res_no <> ?)`, which natively handles SQL `NULL` semantics when checking new or unlinked bookings.
   * 
   * 3. **Emergency Deployment Status Filtering**:
   * Temporary: Query `s2` checks `res_no IS NULL` without filtering on `depstat`.
   * Revised:  Explicitly filters `d.depstat IN ('Assigned', 'EnRoute', 'AtPickup', 'Completed', 'Aborted')` to ensure valid operational deployment states are checked.
   * 
   * 4. **Explicit Combined Commitment Window Logic**:
   * Temporary: `Used` reservation and its linked deployment count as **one combined commitment** covering from `LEAST(planfrom, assigned)` to `GREATEST(planto, clearat, planend)`.
   * Revised: SQL uses a explicit `CASE` block to handle uncleared trips (`clearat IS NULL`) while evaluating finished trips using `GREATEST`.

5. **Added `personnelConflict` Method**:
   * Revised: adds the mandatory `personnelConflict(...)` method to validate crew member schedule overlaps before assigning drivers or attendants.
*/

public class ResourceConflictService {

    /**
     * Shared service utility that performances resource conflict checks.
 
     * Evaluates whether an ambulance has an overlapping commitment within the half-open interval [from, to).
     * Two intervals [A, B) and [C, D) overlap if and only if: (A < D AND B > C).
 
     * Rules Implemented:
     * 1. A 'Used' reservation and its linked deployment form ONE combined commitment window covering
     *  from LEAST(planfrom, assigned) to GREATEST(planto, clearat, planend).
     * 2. An uncleared deployment (clearat IS NULL) CONTINUES TO BLOCK the vehicle indefinitely,
     *    even if planend has passed.
     * 3. 'Cancelled' or 'Superseded' reservations do NOT block.
     *
     * @param c Existing database connection (supports transaction contexts)
     * @param ambNo Vehicle ID to check
     * @param from Start of target window (inclusive)
     * @param to End of target window (exclusive)
     * @param excludeResNo Reservation ID to ignore (used when editing an existing reservation)
     * @return true if an overlap exists; false otherwise 
     */
    
    public static boolean ambulanceConflict(Connection c, String ambNo,
                          LocalDateTime from, LocalDateTime to, String excludeResNo)
                          throws SQLException {

        // Unified query combining linked reservations and unlinked emergency deployments
        String sql = "SELECT COUNT(*) FROM ("
                   // Subquery 1: Linked Reservations & Deployments (Combined Commitment Window)
                   + "  SELECT r.amb_no, "
                   + "         LEAST(r.planfrom, COALESCE(d.assigned, r.planfrom)) AS comm_start, "
                   + "         CASE "
                   + "           WHEN d.dep_no IS NOT NULL AND d.clearat IS NULL THEN CAST('9999-12-31 23:59:59' AS DATETIME) "
                   + "           ELSE GREATEST(r.planto, COALESCE(d.clearat, d.planend, r.planto)) "
                   + "         END AS comm_end "
                   + "  FROM reservations r "
                   + "  LEFT JOIN deployments d ON r.res_no = d.res_no "
                   + "  WHERE r.amb_no = ? "
                   + "    AND r.resstat IN ('Reserved', 'Used') "
                   + "    AND (? IS NULL OR r.res_no <> ?) "

                   + "  UNION ALL "

                   // Subquery 2: Unlinked Emergency Deployments
                   + "  SELECT d.amb_no, "
                   + "         d.assigned AS comm_start, "
                   + "         CASE "
                   + "           WHEN d.clearat IS NULL THEN CAST('9999-12-31 23:59:59' AS DATETIME) "
                   + "           ELSE GREATEST(COALESCE(d.clearat, d.planend), d.planend) "
                   + "         END AS comm_end "
                   + "  FROM deployments d "
                   + "  WHERE d.res_no IS NULL "
                   + "    AND d.amb_no = ? "
                   + "    AND d.depstat IN ('Assigned', 'EnRoute', 'AtPickup', 'Completed', 'Aborted') "
                   + ") active_commitments "
                   + "WHERE comm_start < ? AND comm_end > ?"; // Mathematical condition for half-open interval overlap

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ambNo);
            ps.setString(2, excludeResNo);
            ps.setString(3, excludeResNo);
            ps.setString(4, ambNo);
            ps.setObject(5, to);    // Candidate End time (exclusive boundary)
            ps.setObject(6, from);  // Candidate Start time (inclusive boundary)

            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0; // True if 1 or more overlapping commitments found
            }
        }
    }
    
    /**
     * Checks if a personnel member has an overlapping commitment on another deployment.
     * Required for validating Crew assignments before departure.
     *
     * @param c Existing database connection
     * @param perNo Personnel ID to check
     * @param from Start of window
     * @param to End of window
     * @param excludeDepNo Deployment ID to ignore (used when editing existing deployment)
     * @return true if personnel has an active overlapping deployment
     */
    
    public static boolean personnelConflict(Connection c, String perNo,
            LocalDateTime from, LocalDateTime to, String excludeDepNo) throws SQLException {

        String sql = "SELECT COUNT(*) FROM crew c "
                   + "JOIN deployments d ON c.dep_no = d.dep_no "
                   + "WHERE c.per_no = ? "
                   + "  AND (? IS NULL OR d.dep_no <> ?) "
                   + "  AND d.assigned < ? "
                   + "  AND (d.clearat IS NULL OR GREATEST(COALESCE(d.clearat, d.planend), d.planend) > ?)";

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, perNo);
            ps.setString(2, excludeDepNo);
            ps.setString(3, excludeDepNo);
            ps.setObject(4, to);
            ps.setObject(5, from);

            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }
}