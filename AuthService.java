package service;

import db.DBConnection;
import model.Admin;
import model.Citizen;

import java.sql.*;
import java.time.LocalDateTime;

/**
 * Registration and login for both roles.
 * Syllabus: JDBC (PreparedStatement prevents SQL injection), exception handling.
 */
public class AuthService {

    /**
     * Register a new citizen. Returns the new citizen_id, or -1 if the
     * email/mobile already exists or a DB error occurs.
     */
    public int registerCitizen(Citizen c) {
        String sql = "INSERT INTO citizen " +
                "(first_name,last_name,email,mobile,password,address,city,state,pincode,reg_date) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, c.getFirstName());
            ps.setString(2, c.getLastName());
            ps.setString(3, c.getEmail());
            ps.setString(4, c.getMobile());
            ps.setString(5, c.getPassword());
            ps.setString(6, c.getAddress());
            ps.setString(7, c.getCity());
            ps.setString(8, c.getState());
            ps.setString(9, c.getPincode());
            ps.setTimestamp(10, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            return -1;
        } catch (SQLIntegrityConstraintViolationException dup) {
            System.out.println("  ! Email or mobile already registered.");
            return -1;
        } catch (SQLException e) {
            System.out.println("  ! Registration failed: " + e.getMessage());
            return -1;
        }
    }

    /** Returns the Citizen on success, or null on bad credentials. */
    public Citizen loginCitizen(String email, String password) {
        String sql = "SELECT * FROM citizen WHERE email=? AND password=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Citizen c = new Citizen();
                    c.setCitizenId(rs.getInt("citizen_id"));
                    c.setFirstName(rs.getString("first_name"));
                    c.setLastName(rs.getString("last_name"));
                    c.setEmail(rs.getString("email"));
                    c.setMobile(rs.getString("mobile"));
                    c.setCity(rs.getString("city"));
                    c.setState(rs.getString("state"));
                    return c;
                }
            }
        } catch (SQLException e) {
            System.out.println("  ! Login error: " + e.getMessage());
        }
        return null;
    }

    /** Returns the Admin on success, or null on bad credentials. */
    public Admin loginAdmin(String email, String password) {
        String sql = "SELECT admin_id,name,email FROM admin WHERE email=? AND password=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Admin(rs.getInt("admin_id"), rs.getString("name"), rs.getString("email"));
                }
            }
        } catch (SQLException e) {
            System.out.println("  ! Login error: " + e.getMessage());
        }
        return null;
    }
}
