package voyageverse;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserDao {

    public void register(String name, String email, String password) throws VoyageException {
        String check = "SELECT user_id FROM users WHERE email = ?";
        String insert = "INSERT INTO users (full_name, email, password) VALUES (?, ?, ?)";
        try (Connection con = Db.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(check)) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        throw new VoyageException("This email is already registered. Please login.");
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement(insert)) {
                ps.setString(1, name);
                ps.setString(2, email);
                ps.setString(3, password);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new VoyageException("Registration failed: " + e.getMessage(), e);
        }
    }

    /** Returns the User when email and password match, otherwise null. */
    public User login(String email, String password) throws VoyageException {
        String sql = "SELECT user_id, full_name, email FROM users WHERE email = ? AND password = ?";
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new User(rs.getInt("user_id"), rs.getString("full_name"), rs.getString("email"));
                }
                return null;
            }
        } catch (SQLException e) {
            throw new VoyageException("Login failed: " + e.getMessage(), e);
        }
    }
}