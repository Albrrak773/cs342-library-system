import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

// Handles student registration and login for both students and librarians.
public class AuthService {

    private static final int MAX_ATTEMPTS = 3;
    private static final long LOCK_MS = 30000;

    private Map<String, Integer> failedAttempts = new HashMap<>();
    private Map<String, Long> lockedUntil = new HashMap<>();

    public User login(String emailText, String password) throws LibraryException {
        String email = Validator.email(emailText);
        if (password == null || password.isEmpty()) {
            throw LibraryException.warning("Password is required.");
        }

        Long until = lockedUntil.get(email);
        if (until != null && until > System.currentTimeMillis()) {
            long secondsLeft = (until - System.currentTimeMillis()) / 1000 + 1;
            throw LibraryException.error("Too many failed attempts. Try again in " + secondsLeft + " seconds.");
        }

        User user = checkCredentials(email, password);
        if (user == null) {
            int count = failedAttempts.getOrDefault(email, 0) + 1;
            if (count >= MAX_ATTEMPTS) {
                failedAttempts.remove(email);
                lockedUntil.put(email, System.currentTimeMillis() + LOCK_MS);
                throw LibraryException.error("Invalid email or password. Login is locked for 30 seconds after 3 failed attempts.");
            }
            failedAttempts.put(email, count);
            throw LibraryException.error("Invalid email or password. Attempt " + count + " of " + MAX_ATTEMPTS + ".");
        }

        failedAttempts.remove(email);
        lockedUntil.remove(email);
        return user;
    }

    private User checkCredentials(String email, String password) throws LibraryException {
        try (Connection conn = Database.getConnection()) {
            // Check students table first
            String studentSql = "SELECT student_id, full_name, password_hash, salt FROM students WHERE email = ?";
            try (PreparedStatement ps = conn.prepareStatement(studentSql)) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String hash = Database.hashPassword(password, rs.getString("salt"));
                        if (hash.equals(rs.getString("password_hash"))) {
                            return new User(rs.getString("student_id"), rs.getString("full_name"), "STUDENT");
                        }
                        return null;
                    }
                }
            }

            // Then check librarians table
            String librarianSql = "SELECT librarian_id, full_name, password_hash, salt FROM librarians WHERE email = ?";
            try (PreparedStatement ps = conn.prepareStatement(librarianSql)) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String hash = Database.hashPassword(password, rs.getString("salt"));
                        if (hash.equals(rs.getString("password_hash"))) {
                            return new User(rs.getString("librarian_id"), rs.getString("full_name"), "LIBRARIAN");
                        }
                        return null;
                    }
                }
            }
            return null;
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    public void register(String idText, String nameText, String emailText, String password, String confirm)
            throws LibraryException {
        String id = Validator.studentId(idText);
        String name = Validator.fullName(nameText);
        String email = Validator.email(emailText);
        Validator.newPassword(password, confirm);

        try (Connection conn = Database.getConnection()) {
            if (exists(conn, "SELECT 1 FROM students WHERE student_id = ?", id)) {
                throw LibraryException.warning("An account with this student ID already exists.");
            }
            if (exists(conn, "SELECT 1 FROM students WHERE email = ?", email)
                    || exists(conn, "SELECT 1 FROM librarians WHERE email = ?", email)) {
                throw LibraryException.warning("This email is already registered. Please log in instead.");
            }

            String salt = Database.generateSalt();
            String sql = "INSERT INTO students (student_id, full_name, email, password_hash, salt) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, id);
                ps.setString(2, name);
                ps.setString(3, email);
                ps.setString(4, Database.hashPassword(password, salt));
                ps.setString(5, salt);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    private boolean exists(Connection conn, String sql, String value) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
