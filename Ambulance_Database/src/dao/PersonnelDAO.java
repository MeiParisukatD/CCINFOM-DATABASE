package dao;

import db.DBConnection;
import model.Personnel;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PersonnelDAO {

    // helper functions
    private Personnel mapRow(ResultSet rs) throws SQLException{
        Personnel p = new Personnel();
        p.setPerNo(rs.getString("per_no"));
        p.setLastName(rs.getString("lastname"));
        p.setPerNo(rs.getString("frstname"));
        p.setPerNo(rs.getString("jobrole"));
        p.setPerNo(rs.getString("candrive"));
        p.setPerNo(rs.getString("canattnd"));
        p.setPerNo(rs.getString("basecode"));
        p.setPerNo(rs.getString("basename"));
        p.setPerNo(rs.geetDate("regdate").toLocalDate());
        return p;
    }

    // read
        public Personnel findById(String perNo){
            String sql = "SELECT * FROM personnel"
                       + "WHERE per_no = ?";
            try (Connection c = DBConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {

                ps.setString(1, perNo);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? mapRow(rs) : null;
                    }
                }
        }

        public List<String> findContext(String perNo) throws SQLException{
            List<String> lines = new ArrayList<>();

            String sql = "SELECT c.dep_no, c.role, d.req_no, d.depstat"
                       + "FROM crew c JOIN deployments d ON d.dep_no = c.dep_no"
                       + "WHERE c.per_no = ?"
                       + "ORDER BY d.assigned DESC";
            
            try(Connection c = DBConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)){

                ps.setString(1, perNo);
                try(ResultSet rs = ps.executeQuery()){
                    while(rs.next()){
                        lines.add("Deployment" + rs.getString(1)
                                  + " | " + rs.getString(2)
                                  + " | Request " + rs.getString(3)
                                  + " | " +  rs.getString(4));
                    }
                }
                return lines;
            }
        }

    // search

        public List<Personnel> search(String perNo, String name, String job,
                                      String base, String state, String canDrive,
                                      String canAttend) throws SQLException{

            StringBuilder sql = new StringBuilder("SELECT *"
                                                + "FROM personnel"
                                                + "WHERE 1=1");

            List<Object> params = new ArrayList<>();

            if (perNo != null){
                sql.append(" AND per_no = ?");
                params.add(perNo);
            }
            if (name != null){
                sql.append(" AND (lastname LIKE ? OR firstname LIKE ?)"); 
                params.add("%" + name + "%");
                params.add("%" + name + "%");
            }

            if (job != null){
                sql.append(" AND jobrole = ?");
                params.add(job);
            }
            if (base != null){
                sql.append(" AND basecode = ?");
                params.add(base);
            }
            if (state != null){
                sql.append(" AND staffst = ?");
                params.add(state);
            }
            if (canDrive != null){
                sql.append(" AND candrive = ?");
                params.add(canDrive);
            }
            if (canAttend != null){
                sql.append(" AND canattnd = ?");
                params.add(canAttend);
            }

            sql.append(" ORDER BY lastname, frstname, per_no");

            List<Personnel> out = new ArrayList<>();
            try(Connection c = DBConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql.toString())){

                for (int i = 0; i < params.size(); i++){
                    ps.setObject(i+1, params.get(i));
                    try(ResultSet rs = ps.executeQuery()){
                        while(rs.next()){ out.add.mapRow(rs); }
                }
            }
        }
    }

    public int countCrew(String perNo) throws SQLException{
        String sql = "SELECT COUNT(*)"
                   + "FROM crew"
                   + "WHERE per_no = ?";

        try(Connection c = DBConnection.getConnection();
            PreparedStatement ps = c.prepareStatement(sql)){

            ps.setString(1, perNo);
            try(ResultSet rs = ps.executeQuery()){
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public boolean delete(String perNo) throws SQLException{
        String sql = "SELECT COUNT(*)"
                   + "FROM crew"
                   + "WHERE per_no = ?";
        try(Connection c = DBConnection.getConnection();
            PreparedStatement ps = c.prepareStatement(sql)){

            ps.setString(1, perNo);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean update(Personnel p, Personnel original) throws SQLException{
        String sql = "UPDATE personnel"
                   + "SET lastname = ?, firstname = ?, jobrole = ?,"
                   + "candrive = ?, canattnd = ?, basecode = ?, basename = ?, staffst = ?"
                   + "WHERE per_no = ? AND lastname <=> ? AND firstname <=> ? AND jobrole <=> ?"
                   + "AND candrive <=> ? AND canattnd <=> ? AND basecode <=> ? AND basename <=> ? AND staffst <=> ?";

        try(Connections c = DBConnection.getConnection();
            PreparedStatement ps = c.prepareStatement(sql)){
                // sets new values
                ps.setString(1, p.getLastName());
                ps.setString(2, p.getFirstName());
                ps.setString(3, p.getJobRole());
                ps.setString(4, p.getCanDrive());
                ps.setString(5, p.getCanAttend());
                ps.setString(6, p.getBaseCode());
                ps.setString(7, p.getBaseName());
                ps.setString(8, p.getStaffSt());

                ps.setString(9, original.getPerNo());
                ps.setString(10, original.getLastName());
                ps.setString(11, original.getFirstName());
                ps.setString(12, original.getJobRole());
                ps.setString(13, original.getCanDrive());
                ps.setString(14, original.getCanAttend());
                ps.setString(15, original.getBaseCode());
                ps.setString(16, original.getBaseName());
                ps.setString(17, original.getStaffSt());
                
                // does not return true if someone else updated prior to user
                return ps.executeUpdate() == 1;
            }
                

    }

    public List<String[]> bases() throws SQLException{
        List<String[]> out = new ArrayList();
        String sql = "SELECT basecode, MIN(basename)"
                   + "FROM personnel:"
                   + "GROUP BY basecode"
                   + "ORDER BY basecode";
    
        try(Connection c = DBConnection.getConnection();
            PreparedStatement ps = c.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()){

            while(rs.next()){ out.add(new String[]{rs.getString(1), rs.getString(2)}); }
            return out;
        }
    }

    private String nextPerNo(Connection c) throws SQLException{
        
    }

    

    public boolean update(Personnel p, Personnel original) throws SQLException

}
