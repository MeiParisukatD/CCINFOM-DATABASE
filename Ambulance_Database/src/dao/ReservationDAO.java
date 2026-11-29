/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import db.DBConnection;
import model.Request;
import model.Reservation;
import service.ResourceConflictService;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ReservationDAO {

    private static final String DUPLICATE_NO = "That reservation number already exists.";

    // NUMBER GENERATION
    // Next number = highest existing sequence + 1, e.g. RS-2026-00493.
    // Sequences of 90000 and above (old manual test records) are ignored.
    private String nextResNo(Connection c) throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(res_no,'-',-1) AS UNSIGNED)),0) "
                   + "FROM reservations WHERE res_no REGEXP '^RS-[0-9]{4}-[0-9]{5}$' "
                   + "AND CAST(SUBSTRING_INDEX(res_no,'-',-1) AS UNSIGNED) < 90000";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return String.format("RS-%d-%05d", LocalDate.now().getYear(), rs.getInt(1) + 1);
        }
    }

    // GUIDED-CREATION HELPERS (read-only; the real check still happens inside insert)

    private static final String ELIGIBLE_SELECT =
      "SELECT req_no, received, caller, pickup, apptat, reqstat FROM requests q "
    + "WHERE reqtype='Scheduled' AND reqstat IN ('Pending','Accepted') "
    + "AND NOT EXISTS (SELECT 1 FROM reservations r "
    + "                WHERE r.req_no=q.req_no AND r.resstat='Reserved') ";

    private Request mapEligible(ResultSet rs) throws SQLException {
        Request q = new Request();
        q.setReqNo(rs.getString(1));
        q.setReceived(rs.getTimestamp(2).toLocalDateTime());
        q.setCaller(rs.getString(3));
        q.setPickup(rs.getString(4));
        Timestamp appt = rs.getTimestamp(5);
        q.setApptAt(appt == null ? null : appt.toLocalDateTime());
        q.setReqStat(rs.getString(6));
        return q;
    }

    // newest received first, so fresh requests are on the list
    public List<Request> eligibleRequests(int limit) throws SQLException {
        List<Request> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(ELIGIBLE_SELECT + "ORDER BY received DESC, req_no LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) out.add(mapEligible(rs)); }
        }
        return out;
    }

    // for a request number typed by the user; null if it is not eligible
    public Request findEligibleRequest(String reqNo) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(ELIGIBLE_SELECT + "AND req_no=?")) {
            ps.setString(1, reqNo);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapEligible(rs) : null; }
        }
    }

    // Operational ambulances with a FREE/BUSY flag for the given window: {amb_no, unit, base, capacity, FREE|BUSY}
    public List<String[]> ambulanceChoices(LocalDateTime from, LocalDateTime to,
                                           String excludeResNo) throws SQLException {
        List<String[]> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT amb_no, unitname, basecode, capacity FROM ambulances "
                  + "WHERE vehstat='Operational' ORDER BY basecode, amb_no");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    out.add(new String[]{rs.getString(1), rs.getString(2), rs.getString(3),
                                         rs.getString(4), "FREE"});
            }
            for (String[] a : out)
                if (ResourceConflictService.ambulanceConflict(c, a[0], from, to, excludeResNo))
                    a[4] = "BUSY";
        }
        return out;
    }

    // Preview only: no lock is held, so insert/updateTimes still do the final atomic check
    public boolean hasConflict(String ambNo, LocalDateTime from, LocalDateTime to,
                               String excludeResNo) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            return ResourceConflictService.ambulanceConflict(c, ambNo, from, to, excludeResNo);
        }
    }

    // CREATE (if the reservation number is null it is generated here and stored back into r)
    public String insert(Reservation r) throws SQLException {
        boolean auto = r.getResNo() == null;
        for (int attempt = 1; attempt <= 5; attempt++) {
            try (Connection c = DBConnection.getConnection()) {
                c.setAutoCommit(false);                 // start a transaction
                try {
                    if (auto) r.setResNo(nextResNo(c));
                    String err = insertInTx(c, r);
                    if (err != null) {
                        c.rollback();
                        if (auto && DUPLICATE_NO.equals(err)) continue;   // number taken meanwhile: try the next
                        return err;
                    }
                    c.commit();
                    return null;
                } catch (SQLException e) { c.rollback(); throw e; }
            }
        }
        return "Could not allocate a reservation number. Please try again.";
    }

    private String insertInTx(Connection c, Reservation r) throws SQLException {
        if (!r.getPlanTo().isAfter(r.getPlanFrom()))
            return "Planned end must be later than planned start.";

        try (PreparedStatement ps = c.prepareStatement(
                "SELECT vehstat FROM ambulances WHERE amb_no=? FOR UPDATE")) {
            ps.setString(1, r.getAmbNo());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "That ambulance does not exist.";
                if (!"Operational".equals(rs.getString(1)))
                    return "That ambulance is " + rs.getString(1) + ", not Operational.";
            }
        }
        LocalDateTime received;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT reqtype, received, reqstat FROM requests WHERE req_no=? FOR UPDATE")) {
            ps.setString(1, r.getReqNo());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "That request does not exist.";
                if (!"Scheduled".equals(rs.getString(1)))
                    return "Only Scheduled requests can have reservations.";
                String st = rs.getString(3);
                if (!"Pending".equals(st) && !"Accepted".equals(st))
                    return "That request is " + st + "; only Pending or Accepted requests can take a booking.";
                received = rs.getTimestamp(2).toLocalDateTime();
            }
        }
        if (r.getBookedAt().isBefore(received))
            return "Booking time cannot be before the request was received (" + received + ").";

        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM reservations WHERE req_no=? AND resstat='Reserved'")) {
            ps.setString(1, r.getReqNo());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getInt(1) > 0)
                    return "This request already has a current Reserved booking. Use Supersede.";
            }
        }
        if (ResourceConflictService.ambulanceConflict(c, r.getAmbNo(), r.getPlanFrom(), r.getPlanTo(), null))
            return "That ambulance already has a commitment overlapping this time.";

        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO reservations (res_no, req_no, amb_no, bookedat, planfrom, planto, resstat, remarks) "
              + "VALUES (?,?,?,?,?,?,'Reserved',?)")) {
            ps.setString(1, r.getResNo());
            ps.setString(2, r.getReqNo());
            ps.setString(3, r.getAmbNo());
            ps.setTimestamp(4, Timestamp.valueOf(r.getBookedAt()));
            ps.setTimestamp(5, Timestamp.valueOf(r.getPlanFrom()));
            ps.setTimestamp(6, Timestamp.valueOf(r.getPlanTo()));
            ps.setString(7, r.getRemarks());
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            return DUPLICATE_NO;
        }
        return null;
    }

    // READ / SEARCH
    private Reservation mapRow(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setResNo(rs.getString("res_no"));
        r.setReqNo(rs.getString("req_no"));
        r.setAmbNo(rs.getString("amb_no"));
        r.setBookedAt(rs.getTimestamp("bookedat").toLocalDateTime());
        r.setPlanFrom(rs.getTimestamp("planfrom").toLocalDateTime());
        r.setPlanTo(rs.getTimestamp("planto").toLocalDateTime());
        r.setResStat(rs.getString("resstat"));
        r.setRemarks(rs.getString("remarks"));
        return r;
    }

    public Reservation findById(String resNo) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM reservations WHERE res_no=?")) {
            ps.setString(1, resNo);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapRow(rs) : null; }
        }
    }

    public List<String> findContext(String resNo) throws SQLException {
        List<String> lines = new ArrayList<>();
        String sql = "SELECT q.reqtype, q.caller, q.pickup, q.reqstat, a.unitname, a.vehstat, a.basecode "
                   + "FROM reservations r JOIN requests q ON q.req_no=r.req_no "
                   + "JOIN ambulances a ON a.amb_no=r.amb_no WHERE r.res_no=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, resNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    lines.add("Request   : " + rs.getString(1) + " | caller " + rs.getString(2)
                            + " | pickup " + rs.getString(3) + " | state " + rs.getString(4));
                    lines.add("Ambulance : " + rs.getString(5) + " | " + rs.getString(6)
                            + " | base " + rs.getString(7));
                }
            }
        }
        return lines;
    }

    public List<Reservation> search(String resNo, String reqNo, String ambNo,
                                    LocalDate from, LocalDate to, String state) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM reservations WHERE 1=1");
        List<Object> p = new ArrayList<>();
        if (resNo != null) { sql.append(" AND res_no=?");  p.add(resNo); }
        if (reqNo != null) { sql.append(" AND req_no=?");  p.add(reqNo); }
        if (ambNo != null) { sql.append(" AND amb_no=?");  p.add(ambNo); }
        if (state != null) { sql.append(" AND resstat=?"); p.add(state); }
        if (from  != null) { sql.append(" AND planfrom >= ?"); p.add(Timestamp.valueOf(from.atStartOfDay())); }
        if (to    != null) { sql.append(" AND planfrom < ?");  p.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay())); }
        sql.append(" ORDER BY planfrom, res_no");

        List<Reservation> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < p.size(); i++) ps.setObject(i + 1, p.get(i));
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) out.add(mapRow(rs)); }
        }
        return out;
    }

    // CANCEL / SUPERSEDE / UPDATE / DELETE
    public String cancel(String resNo) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE reservations SET resstat='Cancelled' WHERE res_no=? AND resstat='Reserved'")) {
            ps.setString(1, resNo);
            if (ps.executeUpdate() == 1) return null;
        }
        Reservation r = findById(resNo);
        return r == null ? "No reservation with that number."
                         : "Only a Reserved booking can be cancelled (this one is " + r.getResStat() + ").";
    }

    public String supersede(String oldResNo, Reservation newR) throws SQLException {
        boolean auto = newR.getResNo() == null;
        for (int attempt = 1; attempt <= 5; attempt++) {
            try (Connection c = DBConnection.getConnection()) {
                c.setAutoCommit(false);
                try {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE reservations SET resstat='Superseded' "
                          + "WHERE res_no=? AND resstat='Reserved' AND req_no=?")) {
                        ps.setString(1, oldResNo);
                        ps.setString(2, newR.getReqNo());
                        if (ps.executeUpdate() != 1) {
                            c.rollback();
                            return "Old booking must be Reserved and belong to the same request.";
                        }
                    }
                    if (auto) newR.setResNo(nextResNo(c));
                    String err = insertInTx(c, newR);   // old one is no longer 'Reserved', so this passes
                    if (err != null) {
                        c.rollback();
                        if (auto && DUPLICATE_NO.equals(err)) continue;
                        return err;
                    }
                    c.commit();
                    return null;
                } catch (SQLException e) { c.rollback(); throw e; }
            }
        }
        return "Could not allocate a reservation number. Please try again.";
    }

    public String updateTimes(String resNo, LocalDateTime from, LocalDateTime to, String remarks,
                              LocalDateTime oldFrom, LocalDateTime oldTo, String oldRemarks) throws SQLException {
        if (!to.isAfter(from)) return "Planned end must be later than planned start.";
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                String amb;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT amb_no, resstat, planfrom, planto, remarks FROM reservations WHERE res_no=? FOR UPDATE")) {
                    ps.setString(1, resNo);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { c.rollback(); return "Reservation not found."; }
                        if (!"Reserved".equals(rs.getString(2))) { c.rollback(); return "Only Reserved bookings can be edited."; }
                        boolean unchanged =
                                rs.getTimestamp(3).toLocalDateTime().equals(oldFrom)
                             && rs.getTimestamp(4).toLocalDateTime().equals(oldTo)
                             && java.util.Objects.equals(rs.getString(5), oldRemarks);
                        if (!unchanged) {
                            c.rollback();
                            return "Another user changed this reservation after you opened it. Open it again and retry.";
                        }
                        amb = rs.getString(1);
                    }
                }
                if (ResourceConflictService.ambulanceConflict(c, amb, from, to, resNo)) {
                    c.rollback();
                    return "That ambulance has an overlapping commitment.";
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE reservations SET planfrom=?, planto=?, remarks=? WHERE res_no=?")) {
                    ps.setTimestamp(1, Timestamp.valueOf(from));
                    ps.setTimestamp(2, Timestamp.valueOf(to));
                    ps.setString(3, remarks);
                    ps.setString(4, resNo);
                    ps.executeUpdate();
                }
                c.commit();
                return null;
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    public String delete(String resNo) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM deployments WHERE res_no=?")) {
                ps.setString(1, resNo);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) return "A deployment references this booking. It cannot be deleted.";
                }
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM reservations WHERE res_no=?")) {
                ps.setString(1, resNo);
                return ps.executeUpdate() == 1 ? null : "Reservation not found.";
            }
        }
    }
}