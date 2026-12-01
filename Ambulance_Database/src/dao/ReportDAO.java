/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import db.DBConnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReportDAO {

    public List<String[]> requestsByBarangay(LocalDate from, LocalDate to,
            String brgy, String kind, String state, int minCount) throws SQLException {

        StringBuilder sql = new StringBuilder(
            "SELECT q.brgycode, b.brgyname, q.reqtype, q.reqstat, COUNT(*) AS cnt "
          + "FROM requests q JOIN barangays b ON b.brgycode = q.brgycode "
          + "WHERE q.received >= ? AND q.received < ?");

        List<Object> params = new ArrayList<>();
        params.add(Timestamp.valueOf(from.atStartOfDay()));
        params.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay()));   

        if (brgy != null)  { sql.append(" AND q.brgycode = ?"); params.add(brgy); }
        if (kind != null)  { sql.append(" AND q.reqtype = ?"); params.add(kind); }
        if (state != null) { sql.append(" AND q.reqstat = ?"); params.add(state); }

        sql.append(" GROUP BY q.brgycode, b.brgyname, q.reqtype, q.reqstat HAVING COUNT(*) >= ?");
        params.add(minCount);
        sql.append(" ORDER BY cnt DESC, q.brgycode, q.reqtype, q.reqstat");

        List<String[]> rows = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                        rs.getString("brgycode"),
                        rs.getString("brgyname"),
                        rs.getString("reqtype"),
                        rs.getString("reqstat"),
                        String.valueOf(rs.getInt("cnt"))
                    });
                }
            }
        }
        return rows;
    }
}