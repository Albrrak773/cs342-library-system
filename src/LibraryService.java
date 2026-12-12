import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Library rules and database queries for books, loans, and reservations.
public class LibraryService {

    public static final int MAX_ACTIVE_LOANS = 3;
    public static final int LOAN_DAYS = 14;

    public List<Book> searchBooks(String text, String category) throws LibraryException {
        String pattern = "%" + (text == null ? "" : text.trim()) + "%";
        String cat = (category == null) ? "All" : category;
        // Available = copies anyone can borrow now (copies held for READY reservations are not counted)
        String sql = "SELECT book_id, title, author, category, total_copies,"
                + " max(0, available_copies - (SELECT COUNT(*) FROM reservations r"
                + " WHERE r.book_id = books.book_id AND r.status = 'READY')) AS available_copies"
                + " FROM books"
                + " WHERE (title LIKE ? OR author LIKE ?)"
                + " AND (? = 'All' OR category = ?)"
                + " ORDER BY title";

        List<Book> books = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, cat);
            ps.setString(4, cat);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    books.add(new Book(
                            rs.getInt("book_id"),
                            rs.getString("title"),
                            rs.getString("author"),
                            rs.getString("category"),
                            rs.getInt("total_copies"),
                            rs.getInt("available_copies")));
                }
            }
            return books;
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    public void addBook(User user, String titleText, String authorText, String category, String copiesText)
            throws LibraryException {
        requireLibrarian(user);
        String title = Validator.requireText(titleText, "Title", 100);
        String author = Validator.requireText(authorText, "Author", 60);
        int copies = Validator.copies(copiesText);

        String sql = "INSERT INTO books (title, author, category, total_copies, available_copies) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setString(3, category);
            ps.setInt(4, copies);
            ps.setInt(5, copies);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    public void updateBook(User user, int bookId, String titleText, String authorText, String category, String copiesText)
            throws LibraryException {
        requireLibrarian(user);
        String title = Validator.requireText(titleText, "Title", 100);
        String author = Validator.requireText(authorText, "Author", 60);
        int total = Validator.copies(copiesText);

        try (Connection conn = Database.getConnection()) {
            int onLoan = activeLoansForBook(conn, bookId);
            if (total < onLoan) {
                throw LibraryException.warning("Total copies cannot be less than " + onLoan
                        + ", the number of copies students have borrowed now.");
            }

            String sql = "UPDATE books SET title = ?, author = ?, category = ?, total_copies = ?, available_copies = ?"
                    + " WHERE book_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, title);
                ps.setString(2, author);
                ps.setString(3, category);
                ps.setInt(4, total);
                ps.setInt(5, total - onLoan);
                ps.setInt(6, bookId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    public void deleteBook(User user, int bookId) throws LibraryException {
        requireLibrarian(user);
        try (Connection conn = Database.getConnection()) {
            if (activeLoansForBook(conn, bookId) > 0) {
                throw LibraryException.warning("This book cannot be deleted while students still have copies of it.");
            }

            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM reservations WHERE book_id = ?")) {
                    ps.setInt(1, bookId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM loans WHERE book_id = ?")) {
                    ps.setInt(1, bookId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM books WHERE book_id = ?")) {
                    ps.setInt(1, bookId);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    public void lendBook(User librarian, String studentIdText, int bookId) throws LibraryException {
        requireLibrarian(librarian);
        String studentId = checkRegisteredStudent(studentIdText);
        borrowBook(studentId, bookId);
    }

    public void returnBookAtDesk(User librarian, String studentIdText, int bookId) throws LibraryException {
        requireLibrarian(librarian);
        String studentId = checkRegisteredStudent(studentIdText);
        returnBook(studentId, bookId);
    }

    public void borrowBook(String studentId, int bookId) throws LibraryException {
        try (Connection conn = Database.getConnection()) {
            // 1. Prevent duplicate active loan of the same book
            if (hasActiveLoan(conn, studentId, bookId)) {
                throw LibraryException.warning("This student already has an active loan of this book.");
            }

            // 2. Limit each student to 3 active loans
            int active = activeLoansForStudent(conn, studentId);
            if (active >= MAX_ACTIVE_LOANS) {
                throw LibraryException.error("Borrowing limit reached: a student can have at most "
                        + MAX_ACTIVE_LOANS + " books at a time. Return a book first.");
            }

            // 3. Check available copies (a copy held for another student's READY reservation is not free)
            int available = getAvailableCopies(conn, bookId, studentId);
            if (available <= 0) {
                if (readyReservationsForOthers(conn, bookId, studentId) > 0) {
                    throw LibraryException.error("This book is unavailable: the returned copy is held "
                            + "for a student who reserved it. You can reserve it too.");
                }
                throw LibraryException.error("This book is unavailable: no copy is free right now. "
                        + "You can reserve it, and you will be notified when a copy is returned.");
            }

            // Save loan and decrease available copies in one transaction
            conn.setAutoCommit(false);
            try {
                String loanSql = "INSERT INTO loans (student_id, book_id, borrowed_on, due_on)"
                        + " VALUES (?, ?, date('now', 'localtime'), date('now', 'localtime', '+" + LOAN_DAYS + " days'))";
                try (PreparedStatement ps = conn.prepareStatement(loanSql)) {
                    ps.setString(1, studentId);
                    ps.setInt(2, bookId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE books SET available_copies = available_copies - 1 WHERE book_id = ?")) {
                    ps.setInt(1, bookId);
                    ps.executeUpdate();
                }

                String resSql = "UPDATE reservations SET status = 'COMPLETED'"
                        + " WHERE student_id = ? AND book_id = ? AND status IN ('WAITING', 'READY')";
                try (PreparedStatement ps = conn.prepareStatement(resSql)) {
                    ps.setString(1, studentId);
                    ps.setInt(2, bookId);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    public void returnBook(String studentId, int bookId) throws LibraryException {
        try (Connection conn = Database.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int changed;
                String loanSql = "UPDATE loans SET returned_on = date('now', 'localtime')"
                        + " WHERE student_id = ? AND book_id = ? AND returned_on IS NULL";
                try (PreparedStatement ps = conn.prepareStatement(loanSql)) {
                    ps.setString(1, studentId);
                    ps.setInt(2, bookId);
                    changed = ps.executeUpdate();
                }

                if (changed == 0) {
                    conn.rollback();
                    throw LibraryException.warning("This student has no active loan of this book.");
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE books SET available_copies = available_copies + 1 WHERE book_id = ?")) {
                    ps.setInt(1, bookId);
                    ps.executeUpdate();
                }

                // Mark the oldest waiting reservation for this book as READY
                String nextSql = "SELECT reservation_id FROM reservations"
                        + " WHERE book_id = ? AND status = 'WAITING' ORDER BY reservation_id LIMIT 1";
                try (PreparedStatement ps = conn.prepareStatement(nextSql)) {
                    ps.setInt(1, bookId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            int resId = rs.getInt(1);
                            try (PreparedStatement up = conn.prepareStatement(
                                    "UPDATE reservations SET status = 'READY' WHERE reservation_id = ?")) {
                                up.setInt(1, resId);
                                up.executeUpdate();
                            }
                        }
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    public void reserveBook(User student, int bookId) throws LibraryException {
        if (student == null || student.isLibrarian()) {
            throw LibraryException.error("Only a student can reserve books.");
        }
        String studentId = student.getId();

        try (Connection conn = Database.getConnection()) {
            if (hasActiveLoan(conn, studentId, bookId)) {
                throw LibraryException.warning("You already have this book on loan.");
            }

            String resSql = "SELECT COUNT(*) FROM reservations"
                    + " WHERE student_id = ? AND book_id = ? AND status IN ('WAITING', 'READY')";
            try (PreparedStatement ps = conn.prepareStatement(resSql)) {
                ps.setString(1, studentId);
                ps.setInt(2, bookId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw LibraryException.warning("You have already reserved this book.");
                    }
                }
            }

            if (getAvailableCopies(conn, bookId, studentId) > 0) {
                throw LibraryException.warning(
                        "A copy is available now, so there is no need to reserve it. Click Borrow instead.");
            }

            String insertSql = "INSERT INTO reservations (student_id, book_id, reserved_on, status)"
                    + " VALUES (?, ?, datetime('now', 'localtime'), 'WAITING')";
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, studentId);
                ps.setInt(2, bookId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    public void cancelReservation(String studentId, int reservationId) throws LibraryException {
        String sql = "UPDATE reservations SET status = 'CANCELLED'"
                + " WHERE reservation_id = ? AND student_id = ? AND status IN ('WAITING', 'READY')";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            ps.setString(2, studentId);
            if (ps.executeUpdate() == 0) {
                throw LibraryException.warning("Please select one of your waiting or ready reservations.");
            }
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    public List<Object[]> getStudentLoans(String studentId, boolean activeOnly) throws LibraryException {
        String sql = "SELECT l.loan_id, l.book_id, b.title, l.borrowed_on, l.due_on, l.returned_on"
                + " FROM loans l JOIN books b ON b.book_id = l.book_id"
                + " WHERE l.student_id = ?"
                + (activeOnly ? " AND l.returned_on IS NULL" : "")
                + " ORDER BY l.borrowed_on DESC, l.loan_id DESC";

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[] {
                        rs.getInt(1), rs.getInt(2), rs.getString(3),
                        rs.getString(4), rs.getString(5),
                        loanStatus(rs.getString(5), rs.getString(6))
                    });
                }
            }
            return rows;
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    public int getActiveLoanCount(String studentId) throws LibraryException {
        try (Connection conn = Database.getConnection()) {
            return activeLoansForStudent(conn, studentId);
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    public List<Object[]> getStudentReservations(String studentId) throws LibraryException {
        String sql = "SELECT r.reservation_id, b.title, r.reserved_on, r.status"
                + " FROM reservations r JOIN books b ON b.book_id = r.book_id"
                + " WHERE r.student_id = ? ORDER BY r.reserved_on DESC, r.reservation_id DESC";

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[] {
                        rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4)
                    });
                }
            }
            return rows;
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    // Shows student ID and name only (never email or password)
    public List<Object[]> getActiveLoans(User librarian, String studentFilter) throws LibraryException {
        requireLibrarian(librarian);
        String filter = (studentFilter == null) ? "" : studentFilter.trim();
        if (!filter.isEmpty()) {
            filter = Validator.studentId(filter);
        }

        String sql = "SELECT l.loan_id, s.student_id, s.full_name, b.title, l.borrowed_on, l.due_on"
                + " FROM loans l"
                + " JOIN students s ON s.student_id = l.student_id"
                + " JOIN books b ON b.book_id = l.book_id"
                + " WHERE l.returned_on IS NULL AND (? = '' OR s.student_id = ?)"
                + " ORDER BY l.due_on";

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, filter);
            ps.setString(2, filter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[] {
                        rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getString(6), loanStatus(rs.getString(6), null)
                    });
                }
            }
            return rows;
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    public List<Object[]> getAllReservations(User librarian, String status) throws LibraryException {
        requireLibrarian(librarian);
        String st = (status == null) ? "All" : status;
        String sql = "SELECT r.reservation_id, r.student_id, b.title, r.reserved_on, r.status"
                + " FROM reservations r JOIN books b ON b.book_id = r.book_id"
                + " WHERE (? = 'All' OR r.status = ?)"
                + " ORDER BY r.reserved_on DESC, r.reservation_id DESC";

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, st);
            ps.setString(2, st);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[] {
                        rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5)
                    });
                }
            }
            return rows;
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    private void requireLibrarian(User user) throws LibraryException {
        if (user == null || !user.isLibrarian()) {
            throw LibraryException.error("Only a librarian can do this.");
        }
    }

    private String checkRegisteredStudent(String studentIdText) throws LibraryException {
        String id = Validator.studentId(studentIdText);
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM students WHERE student_id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw LibraryException.warning("No student is registered with ID " + id + ".");
                }
            }
            return id;
        } catch (SQLException e) {
            throw Database.databaseError(e);
        }
    }

    private boolean hasActiveLoan(Connection conn, String studentId, int bookId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM loans WHERE student_id = ? AND book_id = ? AND returned_on IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ps.setInt(2, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private int activeLoansForStudent(Connection conn, String studentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM loans WHERE student_id = ? AND returned_on IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private int activeLoansForBook(Connection conn, int bookId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM loans WHERE book_id = ? AND returned_on IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    // Free copies for this student: copies on the shelf minus copies held for other students' READY reservations
    private int getAvailableCopies(Connection conn, int bookId, String studentId) throws SQLException {
        String sql = "SELECT available_copies FROM books WHERE book_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                int onShelf = rs.next() ? rs.getInt(1) : 0;
                return onShelf - readyReservationsForOthers(conn, bookId, studentId);
            }
        }
    }

    private int readyReservationsForOthers(Connection conn, int bookId, String studentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservations WHERE book_id = ? AND status = 'READY' AND student_id <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            ps.setString(2, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private String loanStatus(String dueOn, String returnedOn) {
        if (returnedOn != null) {
            return "Returned " + returnedOn;
        }
        String today = LocalDate.now().toString();
        return dueOn.compareTo(today) < 0 ? "Overdue" : "On time";
    }
}
