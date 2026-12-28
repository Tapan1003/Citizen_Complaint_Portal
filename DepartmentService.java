package service;

import db.DBConnection;

import java.sql.*;
import java.util.LinkedHashMap;
import java.util.Map;

/** Reads departments and their teams (for the admin assign menu). */
public class DepartmentService {

    /** dept_id -> department name, in insertion order. */
    public Map<Integer, String> listDepartments() {
        Map<Integer, String> map = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT dept_id,name FROM department ORDER BY dept_id")) {
            while (rs.next()) map.put(rs.getInt("dept_id"), rs.getString("name"));
        } catch (SQLException e) {
            System.out.println("  ! Could not load departments: " + e.getMessage());
        }
        return map;
    }

    /** Look up a department's id by its exact name (null if not found). */
    public Integer getDeptIdByName(String name) {
        String sql = "SELECT dept_id FROM department WHERE name=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("dept_id");
            }
        } catch (SQLException e) {
            System.out.println("  ! Could not look up department: " + e.getMessage());
        }
        return null;
    }

    /** team_id -> team name for one department. */
    public Map<Integer, String> listTeams(int deptId) {
        Map<Integer, String> map = new LinkedHashMap<>();
        String sql = "SELECT team_id,name FROM team WHERE dept_id=? ORDER BY team_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, deptId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) map.put(rs.getInt("team_id"), rs.getString("name"));
            }
        } catch (SQLException e) {
            System.out.println("  ! Could not load teams: " + e.getMessage());
        }
        return map;
    }
}