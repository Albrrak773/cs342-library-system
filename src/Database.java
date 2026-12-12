import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Base64;

// Handles the SQLite JDBC connection, table setup, sample data, and password hashing.
public class Database {

    private static final String URL = "jdbc:sqlite:library.db";

    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(URL);
        // SQLite disables foreign keys by default, so enable them on each connection
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return conn;
    }

    public static LibraryException databaseError(SQLException e) {
        // Log details for developers only; never expose SQL or file paths in the GUI
        System.err.println("Database error: " + e.getMessage());
        return LibraryException.error(
                "The library database is not available right now. Your change was not saved. Please try again.");
    }

    public static String generateSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    // Hashes salt + password with SHA-256 so plain passwords are never stored in library.db
    public static String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((salt + ":" + password).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    public static void initialize() throws SQLException {
        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS students ("
                    + " student_id TEXT PRIMARY KEY CHECK (length(student_id) = 9),"
                    + " full_name TEXT NOT NULL,"
                    + " email TEXT NOT NULL UNIQUE,"
                    + " password_hash TEXT NOT NULL,"
                    + " salt TEXT NOT NULL,"
                    + " created_on TEXT NOT NULL DEFAULT (date('now')))");

            st.execute("CREATE TABLE IF NOT EXISTS librarians ("
                    + " librarian_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " full_name TEXT NOT NULL,"
                    + " email TEXT NOT NULL UNIQUE,"
                    + " password_hash TEXT NOT NULL,"
                    + " salt TEXT NOT NULL)");

            st.execute("CREATE TABLE IF NOT EXISTS books ("
                    + " book_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " title TEXT NOT NULL,"
                    + " author TEXT NOT NULL,"
                    + " category TEXT NOT NULL,"
                    + " total_copies INTEGER NOT NULL CHECK (total_copies >= 0),"
                    + " available_copies INTEGER NOT NULL,"
                    + " CHECK (available_copies >= 0 AND available_copies <= total_copies))");

            // Active loans have returned_on = NULL
            st.execute("CREATE TABLE IF NOT EXISTS loans ("
                    + " loan_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " student_id TEXT NOT NULL REFERENCES students(student_id),"
                    + " book_id INTEGER NOT NULL REFERENCES books(book_id),"
                    + " borrowed_on TEXT NOT NULL,"
                    + " due_on TEXT NOT NULL,"
                    + " returned_on TEXT)");

            st.execute("CREATE TABLE IF NOT EXISTS reservations ("
                    + " reservation_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " student_id TEXT NOT NULL REFERENCES students(student_id),"
                    + " book_id INTEGER NOT NULL REFERENCES books(book_id),"
                    + " reserved_on TEXT NOT NULL,"
                    + " status TEXT NOT NULL CHECK (status IN ('WAITING', 'READY', 'COMPLETED', 'CANCELLED')))");

            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM books")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    insertSampleData(conn);
                }
            }
        }
    }

    private static void insertSampleData(Connection conn) throws SQLException {
        String[][] books = {
            {"Introduction to Algorithms", "Thomas H. Cormen", "Computer Science", "3"},
            {"Java: How to Program", "Paul Deitel", "Computer Science", "4"},
            {"Database System Concepts", "Abraham Silberschatz", "Computer Science", "2"},
            {"Clean Code", "Robert C. Martin", "Computer Science", "1"},
            {"Computer Graphics with OpenGL", "Donald Hearn", "Computer Science", "1"},
            {"Numerical Methods for Engineers", "Steven C. Chapra", "Mathematics", "3"},
            {"Operations Research: An Introduction", "Hamdy A. Taha", "Mathematics", "2"},
            {"Calculus: Early Transcendentals", "James Stewart", "Mathematics", "5"},
            {"Fundamentals of Physics", "David Halliday", "Physics", "2"},
            {"Software Engineering", "Ian Sommerville", "Software Engineering", "3"},
            {"The Pragmatic Programmer", "Andrew Hunt", "Software Engineering", "1"},
            {"Riyad as-Salihin", "Imam an-Nawawi", "Islamic Studies", "4"},
            {"English Grammar in Use", "Raymond Murphy", "Languages", "2"}
        };

        String sql = "INSERT INTO books (title, author, category, total_copies, available_copies) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (String[] b : books) {
                int copies = Integer.parseInt(b[3]);
                ps.setString(1, b[0]);
                ps.setString(2, b[1]);
                ps.setString(3, b[2]);
                ps.setInt(4, copies);
                ps.setInt(5, copies);
                ps.executeUpdate();
            }
        }

        insertLibrarian(conn, "Library Admin", "librarian@qu.edu.sa", "Library@2026");
        insertStudent(conn, "441100001", "Ahmed Alharbi", "441100001@qu.edu.sa", "Student@2026");
        insertStudent(conn, "441100002", "Sara Alotaibi", "441100002@qu.edu.sa", "Student@2026");

        // Sample loans (book 5 has 1 copy held by Sara, so it starts unavailable; book 9 is overdue)
        insertLoan(conn, "441100001", 1, "2026-12-01", null);
        insertLoan(conn, "441100001", 2, "2026-12-03", null);
        insertLoan(conn, "441100001", 6, "2026-11-10", "2026-11-20");
        insertLoan(conn, "441100002", 5, "2026-11-20", null);
        insertLoan(conn, "441100002", 9, "2026-11-15", null);
    }

    private static void insertLoan(Connection conn, String studentId, int bookId, String borrowedOn, String returnedOn)
            throws SQLException {
        String sql = "INSERT INTO loans (student_id, book_id, borrowed_on, due_on, returned_on)"
                + " VALUES (?, ?, ?, date(?, '+14 days'), ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ps.setInt(2, bookId);
            ps.setString(3, borrowedOn);
            ps.setString(4, borrowedOn);
            ps.setString(5, returnedOn);
            ps.executeUpdate();
        }
        if (returnedOn == null) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE books SET available_copies = available_copies - 1 WHERE book_id = ?")) {
                ps.setInt(1, bookId);
                ps.executeUpdate();
            }
        }
    }

    private static void insertLibrarian(Connection conn, String name, String email, String password) throws SQLException {
        String salt = generateSalt();
        String sql = "INSERT INTO librarians (full_name, email, password_hash, salt) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, hashPassword(password, salt));
            ps.setString(4, salt);
            ps.executeUpdate();
        }
    }

    private static void insertStudent(Connection conn, String id, String name, String email, String password)
            throws SQLException {
        String salt = generateSalt();
        String sql = "INSERT INTO students (student_id, full_name, email, password_hash, salt) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.setString(2, name);
            ps.setString(3, email);
            ps.setString(4, hashPassword(password, salt));
            ps.setString(5, salt);
            ps.executeUpdate();
        }
    }
}
