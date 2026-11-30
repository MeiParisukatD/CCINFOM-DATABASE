/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import db.DBConnection;
import model.Request;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RequestDAO {

    // NUMBER GENERATION
    // Next number = highest existing sequence + 1, e.g. RQ-2026-00844.
    // Sequences of 90000 and above (old manual test records) are ignored.
    private String nextReqNo(Connection c) throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(req_no,'-',-1) AS UNSIGNED)),0) "
                   + "FROM requests WHERE req_no REGEXP '^RQ-[0-9]{4}-[0-9]{5}$' "
                   + "AND CAST(SUBSTRING_INDEX(req_no,'-',-1) AS UNSIGNED) < 90000";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return String.format("RQ-%d-%05d", LocalDate.now().getYear(), rs.getInt(1) + 1);
        }
    }

    // CREATE (the request number is generated here and stored back into r)
    public boolean insert(Request r) throws SQLException {
        String sql = "INSERT INTO requests (req_no, reqtype, received, caller, phone, patref, "
                   + "pickup, dest, brgycode, brgyname, reqstat, apptat, apptref, incdtype, callref, remarks) "
                   + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

        for (int attempt = 1; attempt <= 5; attempt++) {
            try (Connection c = DBConnection.getConnection()) {
                r.setReqNo(nextReqNo(c));
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, r.getReqNo());
                    ps.setString(2, r.getReqType());
                    ps.setTimestamp(3, Timestamp.valueOf(r.getReceived()));
                    ps.setString(4, r.getCaller());
                    ps.setString(5, r.getPhone());
                    ps.setString(6, r.getPatRef());
                    ps.setString(7, r.getPickup());
                    ps.setString(8, r.getDest());
                    ps.setString(9, r.getBrgyCode());
                    ps.setString(10, r.getBrgyName());
                    ps.setString(11, r.getReqStat());
                    ps.setTimestamp(12, r.getApptAt() == null ? null : Timestamp.valueOf(r.getApptAt()));
                    ps.setString(13, r.getApptRef());
                    ps.setString(14, r.getIncdType());
                    ps.setString(15, r.getCallRef());
                    ps.setString(16, r.getRemarks());
                    return ps.executeUpdate() == 1;
                } catch (SQLException e) {
                    // 1062 = duplicate key: another user took this number a moment ago, so try the next one
                    if (e.getErrorCode() != 1062) throw e;
                }
            }
        }
        throw new SQLException("Could not allocate a request number. Please try again.");
    }

    // barangays already in use: {code, name}, for the pick list
    public List<String[]> barangays() throws SQLException {
        List<String[]> out = new ArrayList<>();
        String sql = "SELECT brgycode, MIN(brgyname) FROM requests GROUP BY brgycode ORDER BY brgycode";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(new String[]{rs.getString(1), rs.getString(2)});
        }
        return out;
    }

    // helper: one DB row -> one Request object
    private Request mapRow(ResultSet rs) throws SQLException {
        Request r = new Request();
        r.setReqNo(rs.getString("req_no"));
        r.setReqType(rs.getString("reqtype"));
        r.setReceived(rs.getTimestamp("received").toLocalDateTime());
        r.setCaller(rs.getString("caller"));
        r.setPhone(rs.getString("phone"));
        r.setPatRef(rs.getString("patref"));
        r.setPickup(rs.getString("pickup"));
        r.setDest(rs.getString("dest"));
        r.setBrgyCode(rs.getString("brgycode"));
        r.setBrgyName(rs.getString("brgyname"));
        r.setReqStat(rs.getString("reqstat"));
        Timestamp appt = rs.getTimestamp("apptat");
        r.setApptAt(appt == null ? null : appt.toLocalDateTime());
        r.setApptRef(rs.getString("apptref"));
        r.setIncdType(rs.getString("incdtype"));
        r.setCallRef(rs.getString("callref"));
        r.setRemarks(rs.getString("remarks"));
        return r;
    }

    // READ
    public Request findById(String reqNo) throws SQLException {
        String sql = "SELECT * FROM requests WHERE req_no = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, reqNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<String> findContext(String reqNo) throws SQLException {
        List<String> lines = new ArrayList<>();
        try (Connection c = DBConnection.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT res_no, amb_no, resstat FROM reservations WHERE req_no = ? ORDER BY planfrom")) {
                ps.setString(1, reqNo);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next())
                        lines.add("Reservation " + rs.getString(1) + " | Ambulance " + rs.getString(2) + " | " + rs.getString(3));
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT dep_no, amb_no, depstat FROM deployments WHERE req_no = ? ORDER BY assigned")) {
                ps.setString(1, reqNo);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next())
                        lines.add("Deployment " + rs.getString(1) + " | Ambulance " + rs.getString(2) + " | " + rs.getString(3));
                }
            }
        }
        return lines;
    }

    // SEARCH / LIST
    public List<Request> search(String reqNo, String caller, String patRef, String pickup,
                                String brgy, String kind, String state,
                                LocalDate from, LocalDate to) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM requests WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (reqNo  != null) { sql.append(" AND req_no = ?");    params.add(reqNo); }
        if (caller != null) { sql.append(" AND caller LIKE ?"); params.add("%" + caller + "%"); }
        if (patRef != null) { sql.append(" AND patref = ?");    params.add(patRef); }
        if (pickup != null) { sql.append(" AND pickup LIKE ?"); params.add("%" + pickup + "%"); }
        if (brgy   != null) { sql.append(" AND brgycode = ?");  params.add(brgy); }
        if (kind   != null) { sql.append(" AND reqtype = ?");   params.add(kind); }
        if (state  != null) { sql.append(" AND reqstat = ?");   params.add(state); }
        if (from   != null) { sql.append(" AND received >= ?"); params.add(Timestamp.valueOf(from.atStartOfDay())); }
        if (to     != null) { sql.append(" AND received < ?");  params.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay())); }

        sql.append(" ORDER BY received DESC, req_no");

        List<Request> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(mapRow(rs));
            }
        }
        return out;
    }

    // UPDATE
    public boolean update(Request r, Request original) throws SQLException {
        String sql = "UPDATE requests SET caller=?, phone=?, patref=?, pickup=?, dest=?, "
                   + "brgycode=?, brgyname=?, reqstat=?, remarks=? "
                   + "WHERE req_no=? AND caller<=>? AND phone<=>? AND patref<=>? AND pickup<=>? "
                   + "AND dest<=>? AND brgycode<=>? AND brgyname<=>? AND reqstat<=>? AND remarks<=>?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            // new values
            ps.setString(1, r.getCaller());
            ps.setString(2, r.getPhone());
            ps.setString(3, r.getPatRef());
            ps.setString(4, r.getPickup());
            ps.setString(5, r.getDest());
            ps.setString(6, r.getBrgyCode());
            ps.setString(7, r.getBrgyName());
            ps.setString(8, r.getReqStat());
            ps.setString(9, r.getRemarks());
            // which record
            ps.setString(10, r.getReqNo());
            ps.setString(11, original.getCaller());
            ps.setString(12, original.getPhone());
            ps.setString(13, original.getPatRef());
            ps.setString(14, original.getPickup());
            ps.setString(15, original.getDest());
            ps.setString(16, original.getBrgyCode());
            ps.setString(17, original.getBrgyName());
            ps.setString(18, original.getReqStat());
            ps.setString(19, original.getRemarks());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean hasActiveDeployment(String reqNo) throws SQLException {
        String sql = "SELECT COUNT(*) FROM deployments WHERE req_no=? "
                   + "AND depstat IN ('Assigned','EnRoute','AtPickup')";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, reqNo);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1) > 0; }
        }
    }

    // SHARED RULES (used by both the console and the GUI; each returns an error message, or null if OK)
    private static final String PHONE_PATTERN = "[0-9+()\\- ]{7,20}";
    private static final String PHONE_MSG = "Phone should have 7-20 characters: digits, spaces, +, -, ( ).";

    private static boolean blank(String s) { return s == null || s.trim().isEmpty(); }

    public String validateNew(Request r) {
        boolean sched = "Scheduled".equals(r.getReqType());
        if (!sched && !"Emergency".equals(r.getReqType())) return "Choose Scheduled or Emergency.";
        if (r.getReceived() == null) return "Received time is required.";

        List<String> missing = new ArrayList<>();
        if (blank(r.getCaller())) missing.add("caller");
        if (blank(r.getPatRef())) missing.add("transport reference");
        if (blank(r.getPickup())) missing.add("pickup");
        if (blank(r.getBrgyCode()) || blank(r.getBrgyName())) missing.add("barangay");
        if (sched) {
            if (r.getApptAt() == null) missing.add("appointment time");
            if (blank(r.getApptRef())) missing.add("appointment reference");
        } else {
            if (blank(r.getIncdType())) missing.add("incident type");
            if (blank(r.getCallRef())) missing.add("call reference");
        }
        if (!missing.isEmpty()) return "Required fields left empty: " + String.join(", ", missing) + ".";

        if (r.getReceived().isAfter(LocalDateTime.now())) return "Received time cannot be in the future.";
        if (r.getPhone() != null && !r.getPhone().matches(PHONE_PATTERN)) return PHONE_MSG;
        if (sched && r.getApptAt().isBefore(r.getReceived()))
            return "Appointment cannot be before the request was received.";
        return null;
    }

    // validate, clear the fields that do not apply to the kind, set Pending, save
    public String create(Request r) throws SQLException {
        String err = validateNew(r);
        if (err != null) return err;
        if ("Scheduled".equals(r.getReqType())) { r.setIncdType(null); r.setCallRef(null); }
        else { r.setApptAt(null); r.setApptRef(null); }
        r.setReqStat("Pending");
        return insert(r) ? null : "Nothing was saved.";
    }

    public String updateChecked(Request r, Request original) throws SQLException {
        List<String> missing = new ArrayList<>();
        if (blank(r.getCaller())) missing.add("caller");
        if (blank(r.getPatRef())) missing.add("transport reference");
        if (blank(r.getPickup())) missing.add("pickup");
        if (!missing.isEmpty()) return "Required fields left empty: " + String.join(", ", missing) + ".";
        if (r.getPhone() != null && !r.getPhone().matches(PHONE_PATTERN)) return PHONE_MSG;
        if (!java.util.Objects.equals(r.getReqStat(), original.getReqStat())) {
            String ns = r.getReqStat();
            if (("Cancelled".equals(ns) || "Pending".equals(ns)) && hasActiveDeployment(r.getReqNo()))
                return "This request has an active deployment.";
            if ("Cancelled".equals(ns) && hasReservedBooking(r.getReqNo()))
                return "This request has a Reserved booking. Cancel or supersede the booking first.";
        }
        return update(r, original) ? null
            : "Not saved: this request was changed or removed by someone else after you opened it. "
            + "Open it again and redo your change.";
    }

    // null = this request may be deleted
    public String deleteBlocker(String reqNo) throws SQLException {
        if (findById(reqNo) == null) return "No request with that number.";
        if (countDependents(reqNo) > 0)
            return "Cannot delete: it has reservations or deployments. Cancel it instead.";
        return null;
    }

    public String deleteChecked(String reqNo) throws SQLException {
        String b = deleteBlocker(reqNo);
        if (b != null) return b;
        return delete(reqNo) ? null : "Nothing deleted.";
    }

    public boolean hasReservedBooking(String reqNo) throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservations WHERE req_no=? AND resstat='Reserved'";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, reqNo);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1) > 0; }
        }
    }

    // DELETE
    public int countDependents(String reqNo) throws SQLException {
        String sql = "SELECT (SELECT COUNT(*) FROM reservations WHERE req_no=?) "
                   + "     + (SELECT COUNT(*) FROM deployments  WHERE req_no=?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, reqNo);
            ps.setString(2, reqNo);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    public boolean delete(String reqNo) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM requests WHERE req_no=?")) {
            ps.setString(1, reqNo);
            return ps.executeUpdate() == 1;
        }
    }
}