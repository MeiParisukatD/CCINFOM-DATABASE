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

    private String nextReqNo(Connection c) throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(req_no,'-',-1) AS UNSIGNED)),0) "
                   + "FROM requests WHERE req_no REGEXP '^RQ-[0-9]{4}-[0-9]{5}$' "
                   + "AND CAST(SUBSTRING_INDEX(req_no,'-',-1) AS UNSIGNED) < 90000";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return String.format("RQ-%d-%05d", LocalDate.now().getYear(), rs.getInt(1) + 1);
        }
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

    // CREATE via stored procedures (sp_create_* manages its own transaction; do not wrap in outer tx)
    public boolean insert(Request r) throws SQLException {
        boolean scheduled = "Scheduled".equals(r.getReqType());
        if (!scheduled && !"Emergency".equals(r.getReqType())) {
            throw new SQLException("Request type must be Scheduled or Emergency.");
        }

        String callSql = scheduled
                ? "{CALL sp_create_scheduled_request(?,?,?,?,?,?,?,?,?,?,?,?)}"
                : "{CALL sp_create_emergency_request(?,?,?,?,?,?,?,?,?,?,?,?)}";

        for (int attempt = 1; attempt <= 5; attempt++) {
            String allocatedReqNo;
            try (Connection c = DBConnection.getConnection()) {
                allocatedReqNo = nextReqNo(c);
            }
            r.setReqNo(allocatedReqNo);

            try (Connection c = DBConnection.getConnection();
                 CallableStatement cs = c.prepareCall(callSql)) {
                cs.setString(1, r.getReqNo().trim());
                cs.setTimestamp(2, Timestamp.valueOf(r.getReceived()));
                cs.setString(3, r.getCaller().trim());
                setNullableString(cs, 4, r.getPhone());
                cs.setString(5, r.getPatRef().trim());
                cs.setString(6, r.getPickup().trim());
                setNullableString(cs, 7, r.getDest());
                cs.setString(8, r.getBrgyCode().trim());
                setNullableString(cs, 9, r.getReqStat());
                setNullableString(cs, 10, r.getRemarks());

                if (scheduled) {
                    setNullableTimestamp(cs, 11, r.getApptAt());
                    setNullableString(cs, 12, r.getApptRef());
                } else {
                    setNullableString(cs, 11, r.getIncdType());
                    setNullableString(cs, 12, r.getCallRef());
                }

                cs.execute();
                return true;
            } catch (SQLException e) {
                // 1062 = duplicate key: another user took this number a moment ago, so try the next one
                if (e.getErrorCode() != 1062) {
                    throw e;
                }
            }
        }
        throw new SQLException("Could not allocate a request number. Please try again.");
    }

    // barangays for the pick list: {code, name}, straight from the barangays table
    public List<String[]> barangays() throws SQLException {
        List<String[]> out = new ArrayList<>();
        String sql = "SELECT brgycode, brgyname FROM barangays ORDER BY brgycode";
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
        String sql = "SELECT * FROM v_requests WHERE req_no = ?";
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
        StringBuilder sql = new StringBuilder("SELECT * FROM v_requests WHERE 1=1");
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

    // UPDATE (subtype fields live in scheduled_requests / emergency_requests)
    public boolean update(Request r, Request original) throws SQLException {
        String sql = "UPDATE requests SET caller=?, phone=?, patref=?, pickup=?, dest=?, "
                   + "brgycode=?, reqstat=?, remarks=? "
                   + "WHERE req_no=? AND caller<=>? AND phone<=>? AND patref<=>? AND pickup<=>? "
                   + "AND dest<=>? AND brgycode<=>? AND reqstat<=>? AND remarks<=>?";
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                boolean updated;
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, r.getCaller());
                    ps.setString(2, r.getPhone());
                    ps.setString(3, r.getPatRef());
                    ps.setString(4, r.getPickup());
                    ps.setString(5, r.getDest());
                    ps.setString(6, r.getBrgyCode());
                    ps.setString(7, r.getReqStat());
                    ps.setString(8, r.getRemarks());

                    ps.setString(9, r.getReqNo());
                    ps.setString(10, original.getCaller());
                    ps.setString(11, original.getPhone());
                    ps.setString(12, original.getPatRef());
                    ps.setString(13, original.getPickup());
                    ps.setString(14, original.getDest());
                    ps.setString(15, original.getBrgyCode());
                    ps.setString(16, original.getReqStat());
                    ps.setString(17, original.getRemarks());
                    updated = ps.executeUpdate() == 1;
                }

                if (!updated) {
                    c.rollback();
                    return false;
                }

                if ("Scheduled".equals(r.getReqType()) && r.getApptAt() != null && r.getApptRef() != null) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE scheduled_requests SET apptat=?, apptref=? WHERE req_no=?")) {
                        ps.setTimestamp(1, Timestamp.valueOf(r.getApptAt()));
                        ps.setString(2, r.getApptRef().trim());
                        ps.setString(3, r.getReqNo());
                        ps.executeUpdate();
                    }

                } else if ("Emergency".equals(r.getReqType()) && r.getIncdType() != null && r.getCallRef() != null) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE emergency_requests SET incdtype=?, callref=? WHERE req_no=?")) {
                        ps.setString(1, r.getIncdType().trim());
                        ps.setString(2, r.getCallRef().trim());
                        ps.setString(3, r.getReqNo());
                        ps.executeUpdate();
                    }
                }

                c.commit();
                return true;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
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

    // SHARED RULES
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
        if (blank(r.getBrgyCode())) missing.add("barangay");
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
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                for (String sub : new String[]{"scheduled_requests", "emergency_requests"}) {
                    try (PreparedStatement ps = c.prepareStatement("DELETE FROM " + sub + " WHERE req_no=?")) {
                        ps.setString(1, reqNo);
                        ps.executeUpdate();
                    }
                }
                boolean deleted;
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM requests WHERE req_no=?")) {
                    ps.setString(1, reqNo);
                    deleted = ps.executeUpdate() == 1;
                }
                if (deleted) c.commit(); else c.rollback();
                return deleted;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }
}