import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.UIManager;

// Local verification and screenshot tool (not included in the submitted ZIP).
// Runs headlessly: java -Djava.awt.headless=true -cp out:lib/sqlite-jdbc.jar Harness <shotsDir>
public class Harness {

    static File shots;
    static int checks = 0;
    static int failures = 0;

    public static void main(String[] args) throws Exception {
        shots = new File(args[0]);
        shots.mkdirs();
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception ignored) {
        }
        UIManager.put("OptionPane.messageFont", new Font("SansSerif", Font.PLAIN, 13));
        Database.initialize();

        AuthService auth = new AuthService();
        LibraryService library = new LibraryService();

        // ------------------------------------------------ Login tests
        LoginPanel login = new LoginPanel(auth, null);
        shot("01 - Login page", login, null);

        login.emailField.setText("ahmed@qu");
        login.passwordField.setText("whatever");
        LibraryException ex = expectThrows("Invalid email rejected",
                () -> auth.login(login.emailField.getText(), new String(login.passwordField.getPassword())),
                "Please enter a valid email address", JOptionPane.WARNING_MESSAGE);
        setLoginError(login, ex);
        shot("02 - Login with an invalid email format (warning)", login, dialog(ex));

        login.emailField.setText("441100001@qu.edu.sa");
        login.passwordField.setText("wrongPass1!");
        ex = expectThrows("Wrong password attempt 1",
                () -> auth.login(login.emailField.getText(), new String(login.passwordField.getPassword())),
                "Invalid email or password. Attempt 1 of 3", JOptionPane.ERROR_MESSAGE);
        setLoginError(login, ex);
        shot("03 - Login with a wrong password (error, attempt 1 of 3)", login, dialog(ex));

        expectThrows("Wrong password attempt 2",
                () -> auth.login("441100001@qu.edu.sa", "wrongPass2!"),
                "Attempt 2 of 3", JOptionPane.ERROR_MESSAGE);
        ex = expectThrows("Third failed attempt locks login",
                () -> auth.login("441100001@qu.edu.sa", "wrongPass3!"),
                "locked for 30 seconds", JOptionPane.ERROR_MESSAGE);
        setLoginError(login, ex);
        shot("04 - Third failed attempt locks the login for 30 seconds", login, dialog(ex));

        expectThrows("Locked account refuses right password",
                () -> auth.login("441100001@qu.edu.sa", "Student@2026"),
                "Too many failed attempts", JOptionPane.ERROR_MESSAGE);
        expectThrows("Unknown email gives generic error",
                () -> auth.login("nobody@qu.edu.sa", "Student@2026"),
                "Invalid email or password", JOptionPane.ERROR_MESSAGE);

        // ------------------------------------------------ Sign Up tests
        SignUpPanel signUp = new SignUpPanel(auth, null);
        shot("05 - Sign Up page", signUp, null);

        fillSignUp(signUp, "44210635", "Faisal Alqahtani", "443100123@qu.edu.sa", "Strong@123", "Strong@123");
        ex = expectThrows("8-digit student ID rejected",
                () -> registerFrom(auth, signUp), "exactly 9 digits", JOptionPane.WARNING_MESSAGE);
        shot("06 - Sign Up with an 8-digit student ID (warning)", signUp, dialog(ex));

        fillSignUp(signUp, "443100123", "Faisal Alqahtani", "443100123@qu.edu.sa", "faisal123", "faisal123");
        ex = expectThrows("Weak password rejected",
                () -> registerFrom(auth, signUp), "uppercase letter", JOptionPane.WARNING_MESSAGE);
        shot("07 - Sign Up with a weak password (password policy)", signUp, dialog(ex));

        fillSignUp(signUp, "443100123", "Faisal Alqahtani", "443100123@qu.edu.sa", "short", "short");
        expectThrows("Short password rejected",
                () -> registerFrom(auth, signUp), "at least 8 characters", JOptionPane.WARNING_MESSAGE);

        fillSignUp(signUp, "443100123", "Faisal Alqahtani", "443100123@qu.edu.sa", "Strong@123", "Strong@124");
        expectThrows("Mismatched passwords rejected",
                () -> registerFrom(auth, signUp), "do not match", JOptionPane.WARNING_MESSAGE);

        fillSignUp(signUp, "443100123", "Faisal 2", "443100123@qu.edu.sa", "Strong@123", "Strong@123");
        expectThrows("Name with digit rejected",
                () -> registerFrom(auth, signUp), "Full name must be", JOptionPane.WARNING_MESSAGE);

        fillSignUp(signUp, "443100123", "Faisal Alqahtani", "441100001@qu.edu.sa", "Strong@123", "Strong@123");
        ex = expectThrows("Duplicate email rejected",
                () -> registerFrom(auth, signUp), "already registered", JOptionPane.WARNING_MESSAGE);
        shot("08 - Sign Up with an email that is already registered (warning)", signUp, dialog(ex));

        fillSignUp(signUp, "441100001", "Faisal Alqahtani", "443100123@qu.edu.sa", "Strong@123", "Strong@123");
        expectThrows("Duplicate student ID rejected",
                () -> registerFrom(auth, signUp), "student ID already exists", JOptionPane.WARNING_MESSAGE);

        fillSignUp(signUp, "443100123", "Faisal Alqahtani", "443100123@qu.edu.sa", "Strong@123", "Strong@123");
        registerFrom(auth, signUp);
        shot("09 - Sign Up succeeds", signUp, infoDialog("Account created. You can log in now."));

        User faisal = auth.login("443100123@qu.edu.sa", "Strong@123");
        check("New student can log in", faisal != null && !faisal.isLibrarian());

        // ------------------------------------------------ Student: Ahmed (2 active loans)
        User ahmed = new AuthService().login("441100001@qu.edu.sa", "Student@2026");
        StudentPanel ahmedPanel = new StudentPanel(ahmed, library, null);
        shot("10 - Student home, Book Catalog tab", ahmedPanel, null);

        ahmedPanel.categoryBox.setSelectedItem("Mathematics");
        check("Category filter shows 3 Mathematics books", ahmedPanel.catalogModel.getRowCount() == 3);
        shot("11 - Catalog filtered by category (JComboBox)", ahmedPanel, null);

        ahmedPanel.showAllButton.doClick(0);
        ahmedPanel.searchField.setText("clean");
        ahmedPanel.searchButton.doClick(0);
        check("Search by title finds Clean Code", ahmedPanel.catalogModel.getRowCount() == 1);
        shot("12 - Catalog search by title", ahmedPanel, null);

        int cleanCodeId = selectRow(ahmedPanel.catalogTable, 1, "Clean Code");
        library.borrowBook(ahmed.getId(), cleanCodeId);
        ahmedPanel.loadCatalog();
        selectRow(ahmedPanel.catalogTable, 1, "Clean Code");
        check("Ahmed now has 3 active loans", library.getActiveLoanCount(ahmed.getId()) == 3);
        shot("13 - Borrow succeeds, available copies drop to 0 and the count shows 3 of 3",
                ahmedPanel, infoDialog("You borrowed \"Clean Code\". Please return it within 14 days."));

        ahmedPanel.showAllButton.doClick(0);
        int javaId = selectRow(ahmedPanel.catalogTable, 1, "Java: How to Program");
        ex = expectThrows("Duplicate active loan refused",
                () -> library.borrowBook(ahmed.getId(), javaId),
                "already has an active loan of this book", JOptionPane.WARNING_MESSAGE);
        shot("14 - Duplicate active loan of the same book (warning)", ahmedPanel, dialog(ex));

        int seId = selectRow(ahmedPanel.catalogTable, 1, "Software Engineering");
        ex = expectThrows("Fourth loan refused (limit 3)",
                () -> library.borrowBook(ahmed.getId(), seId),
                "Borrowing limit reached", JOptionPane.ERROR_MESSAGE);
        shot("15 - Fourth loan refused, limit of 3 reached (error)", ahmedPanel, dialog(ex));

        // ------------------------------------------------ Student: Faisal (new account)
        StudentPanel faisalPanel = new StudentPanel(faisal, library, null);
        int cgId = selectRow(faisalPanel.catalogTable, 1, "Computer Graphics with OpenGL");
        ex = expectThrows("Unavailable book cannot be borrowed",
                () -> library.borrowBook(faisal.getId(), cgId),
                "This book is unavailable", JOptionPane.ERROR_MESSAGE);
        shot("16 - Borrowing a book with no free copy (error)", faisalPanel, dialog(ex));

        int calcId = selectRow(faisalPanel.catalogTable, 1, "Calculus: Early Transcendentals");
        expectThrows("Available book cannot be reserved",
                () -> library.reserveBook(faisal, calcId),
                "no need to reserve", JOptionPane.WARNING_MESSAGE);

        selectRow(faisalPanel.catalogTable, 1, "Computer Graphics with OpenGL");
        library.reserveBook(faisal, cgId);
        faisalPanel.loadCatalog();
        selectRow(faisalPanel.catalogTable, 1, "Computer Graphics with OpenGL");
        shot("17 - Reserving the unavailable book", faisalPanel,
                infoDialog("\"Computer Graphics with OpenGL\" is reserved. Check My Reservations for updates."));

        ex = expectThrows("Duplicate reservation refused",
                () -> library.reserveBook(faisal, cgId),
                "already reserved", JOptionPane.WARNING_MESSAGE);
        shot("18 - Reserving the same book twice (warning)", faisalPanel, dialog(ex));

        expectThrows("Cannot reserve book already on loan",
                () -> library.reserveBook(ahmed, cleanCodeId),
                "already have this book on loan", JOptionPane.WARNING_MESSAGE);

        faisalPanel.tabs.setSelectedIndex(2);
        check("Faisal's reservation is WAITING", faisalPanel.reservationsModel.getElementAt(0).startsWith("WAITING"));
        shot("19 - My Reservations (JList), status WAITING", faisalPanel, null);

        // ------------------------------------------------ Ahmed: loans and return
        ahmedPanel.tabs.setSelectedIndex(1);
        shot("20 - My Loans, active loans", ahmedPanel, null);

        ahmedPanel.loanViewBox.setSelectedIndex(1);
        check("History includes the returned loan", ahmedPanel.loansModel.getRowCount() == 4);
        shot("21 - My Loans, full borrowing history", ahmedPanel, null);

        ahmedPanel.loanViewBox.setSelectedIndex(0);
        int algoId = selectRowByCol(ahmedPanel.loansTable, 2, "Introduction to Algorithms", 1);
        library.returnBook(ahmed.getId(), algoId);
        ahmedPanel.loadLoans();
        check("Ahmed now has 2 active loans", library.getActiveLoanCount(ahmed.getId()) == 2);
        shot("22 - Returning a book (after a Yes-No confirmation)", ahmedPanel,
                infoDialog("\"Introduction to Algorithms\" has been returned. Thank you."));

        // ------------------------------------------------ Librarian
        User admin = auth.login("librarian@qu.edu.sa", "Library@2026");
        check("Librarian logs in with librarian role", admin.isLibrarian());
        LibrarianPanel lib = new LibrarianPanel(admin, library, null);
        shot("23 - Librarian home, Manage Books tab", lib, null);

        lib.titleField.setText("Head First Java");
        lib.authorField.setText("Kathy Sierra");
        lib.categoryBox.setSelectedItem("Computer Science");
        lib.copiesField.setText("three");
        ex = expectThrows("Non-numeric copies rejected",
                () -> library.addBook(admin, lib.titleField.getText(), lib.authorField.getText(),
                        (String) lib.categoryBox.getSelectedItem(), lib.copiesField.getText()),
                "must be a whole number", JOptionPane.WARNING_MESSAGE);
        shot("24 - Add Book with a non-numeric copy count (warning)", lib, dialog(ex));

        expectThrows("Copies above 99 rejected",
                () -> library.addBook(admin, "Head First Java", "Kathy Sierra", "Computer Science", "150"),
                "between 0 and 99", JOptionPane.WARNING_MESSAGE);
        expectThrows("Empty title rejected",
                () -> library.addBook(admin, "", "Kathy Sierra", "Computer Science", "2"),
                "Title is required", JOptionPane.WARNING_MESSAGE);

        library.addBook(admin, "Head First Java", "Kathy Sierra", "Computer Science", "2");
        lib.loadBooks();
        int hfjId = selectRow(lib.booksTable, 1, "Head First Java");
        shot("25 - Book added, row selected fills the form", lib, infoDialog("The book was added."));

        library.updateBook(admin, hfjId, "Head First Java", "Kathy Sierra", "Computer Science", "3");
        lib.loadBooks();

        selectRow(lib.booksTable, 1, "Computer Graphics with OpenGL");
        lib.copiesField.setText("0");
        ex = expectThrows("Copies below active loans rejected",
                () -> library.updateBook(admin, cgId, "Computer Graphics with OpenGL", "Donald Hearn", "Computer Science", "0"),
                "cannot be less than 1", JOptionPane.WARNING_MESSAGE);
        shot("26 - Update refused, total copies below copies on loan (warning)", lib, dialog(ex));

        ex = expectThrows("Delete refused while on loan",
                () -> library.deleteBook(admin, cgId),
                "cannot be deleted while students still have copies", JOptionPane.WARNING_MESSAGE);
        shot("27 - Delete refused while the book is on loan (warning)", lib, dialog(ex));

        library.deleteBook(admin, hfjId);
        lib.loadBooks();

        // Circulation tab
        lib.tabs.setSelectedIndex(1);
        selectBook(lib, "Computer Graphics with OpenGL");
        lib.studentIdField.setText("4411-0002");
        ex = expectThrows("Invalid student ID format rejected",
                () -> library.returnBookAtDesk(admin, lib.studentIdField.getText(), cgId),
                "exactly 9 digits", JOptionPane.WARNING_MESSAGE);
        setCircError(lib, ex);
        shot("28 - Circulation with an invalid student ID (warning)", lib, dialog(ex));

        lib.studentIdField.setText("449999999");
        ex = expectThrows("Unregistered student ID rejected",
                () -> library.lendBook(admin, lib.studentIdField.getText(), cgId),
                "No student is registered with ID 449999999", JOptionPane.WARNING_MESSAGE);
        setCircError(lib, ex);
        shot("29 - Circulation with an unregistered student ID (warning)", lib, dialog(ex));

        lib.studentIdField.setText("441100002");
        library.returnBookAtDesk(admin, "441100002", cgId);
        lib.circulationStatus.setText("\"Computer Graphics with OpenGL\" was returned by student 441100002.");
        lib.circulationStatus.setForeground(new Color(0, 110, 50));
        lib.loadBookChoices();
        shot("30 - Sara returns Computer Graphics at the desk", lib, null);

        lib.tabs.setSelectedIndex(3);
        check("Faisal's reservation became READY", "READY".equals(lib.reservationsModel.getValueAt(0, 4)));
        shot("31 - Reservations tab, Faisal's reservation is READY", lib, null);

        lib.tabs.setSelectedIndex(2);
        shot("32 - Active Loans, with overdue loans marked", lib, null);

        expectThrows("Invalid student ID filter rejected",
                () -> library.getActiveLoans(admin, "abc"),
                "exactly 9 digits", JOptionPane.WARNING_MESSAGE);
        lib.loanFilterField.setText("441100001");
        lib.filterButton.doClick(0);
        check("Filter shows Ahmed's 2 loans", lib.loansModel.getRowCount() == 2);
        shot("33 - Active Loans filtered by student ID", lib, null);

        // Faisal borrows Computer Graphics -> reservation COMPLETED
        library.borrowBook(faisal.getId(), cgId);
        faisalPanel.tabs.setSelectedIndex(2);
        faisalPanel.loadReservations();
        check("Faisal's reservation is COMPLETED", faisalPanel.reservationsModel.getElementAt(0).startsWith("COMPLETED"));
        shot("34 - Faisal borrowed the returned copy, reservation COMPLETED", faisalPanel, null);

        // Ahmed reserves Computer Graphics (now unavailable again) and cancels
        library.reserveBook(ahmed, cgId);
        List<Object[]> ahmedRes = library.getStudentReservations(ahmed.getId());
        check("Ahmed created a WAITING reservation", ahmedRes.size() == 1 && "WAITING".equals(ahmedRes.get(0)[3]));
        library.cancelReservation(ahmed.getId(), (Integer) ahmedRes.get(0)[0]);
        ahmedRes = library.getStudentReservations(ahmed.getId());
        check("Ahmed cancelled the reservation", "CANCELLED".equals(ahmedRes.get(0)[3]));

        // ------------------------------------------------ Security checks
        expectThrows("Student cannot add books",
                () -> library.addBook(ahmed, "X", "Y", "Other", "1"),
                "Only a librarian", JOptionPane.ERROR_MESSAGE);
        expectThrows("Librarian cannot reserve books",
                () -> library.reserveBook(admin, 1),
                "Only a student", JOptionPane.ERROR_MESSAGE);
        List<Book> injected = library.searchBooks("' OR 1=1 --", "All");
        check("SQL injection text in search finds nothing", injected.isEmpty());
        expectThrows("SQL injection in login rejected",
                () -> new AuthService().login("x@x.com' OR '1'='1", "a"),
                "valid email", JOptionPane.WARNING_MESSAGE);

        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT password_hash FROM students WHERE student_id = '443100123'")) {
            rs.next();
            String hash = rs.getString(1);
            check("Password stored as SHA-256 hash, not plain text", !hash.contains("Strong@123") && hash.length() == 44);
        }

        // ------------------------------------------------ Database failure test
        lib.tabs.setSelectedIndex(0);
        lib.titleField.setText("Any Book");
        lib.authorField.setText("Any Author");
        lib.copiesField.setText("1");
        File db = new File("library.db");
        File moved = new File("library.db.bak");
        check("Move db away", db.renameTo(moved));
        check("Replace db with a directory", new File("library.db").mkdir());
        ex = expectThrows("Database failure gives safe error",
                () -> library.addBook(admin, "Any Book", "Any Author", "Other", "1"),
                "The library database is not available right now", JOptionPane.ERROR_MESSAGE);
        check("No SQL or file path in message", !ex.getMessage().contains("SQL") && !ex.getMessage().contains(".db"));
        shot("35 - Database failure, a safe message with no technical details", lib, dialog(ex));
        new File("library.db").delete();
        moved.renameTo(db);

        System.out.println("\n" + checks + " checks, " + failures + " failed.");
        System.exit(failures == 0 ? 0 : 1);
    }

    interface Action { void run() throws Exception; }

    static void registerFrom(AuthService auth, SignUpPanel p) throws LibraryException {
        auth.register(p.idField.getText(), p.nameField.getText(), p.emailField.getText(),
                new String(p.passwordField.getPassword()), new String(p.confirmField.getPassword()));
    }

    static void fillSignUp(SignUpPanel p, String id, String name, String email, String pw, String confirm) {
        p.idField.setText(id);
        p.nameField.setText(name);
        p.emailField.setText(email);
        p.passwordField.setText(pw);
        p.confirmField.setText(confirm);
    }

    static void setLoginError(LoginPanel p, LibraryException ex) {
        p.passwordField.setText("");
        p.statusLabel.setText(ex.getMessage());
        p.statusLabel.setForeground(new Color(180, 30, 30));
    }

    static void setCircError(LibrarianPanel p, LibraryException ex) {
        p.circulationStatus.setText(ex.getMessage());
        p.circulationStatus.setForeground(new Color(180, 30, 30));
    }

    static LibraryException expectThrows(String name, Action action, String expectedText, int expectedType) {
        try {
            action.run();
            check(name + " (did not throw)", false);
            return LibraryException.error("missing");
        } catch (LibraryException e) {
            boolean ok = e.getMessage() != null && e.getMessage().contains(expectedText)
                    && e.getMessageType() == expectedType;
            check(name, ok);
            if (!ok) {
                System.out.println("      got: [" + e.getMessageType() + "] " + e.getMessage());
            }
            return e;
        } catch (Exception e) {
            check(name + " (unexpected " + e + ")", false);
            return LibraryException.error(e.toString());
        }
    }

    static void check(String name, boolean ok) {
        checks++;
        if (!ok) failures++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }

    static int selectRow(JTable table, int matchCol, String value) {
        return selectRowByCol(table, matchCol, value, 0);
    }

    static int selectRowByCol(JTable table, int matchCol, String value, int idCol) {
        for (int r = 0; r < table.getRowCount(); r++) {
            if (value.equals(table.getValueAt(r, matchCol))) {
                table.setRowSelectionInterval(r, r);
                return (Integer) table.getValueAt(r, idCol);
            }
        }
        check("Row '" + value + "' exists", false);
        return -1;
    }

    static void selectBook(LibrarianPanel lib, String title) {
        for (int i = 0; i < lib.bookBox.getItemCount(); i++) {
            if (lib.bookBox.getItemAt(i).getTitle().equals(title)) {
                lib.bookBox.setSelectedIndex(i);
                return;
            }
        }
        check("Book '" + title + "' in combo", false);
    }

    // ------------------------------------------------ Screenshot rendering

    static final int W = 980, H = 640, BAR = 30;

    static JOptionPane dialog(LibraryException ex) {
        JOptionPane pane = new JOptionPane(ex.getMessage(), ex.getMessageType());
        pane.putClientProperty("title", ex.getDialogTitle());
        return pane;
    }

    static JOptionPane infoDialog(String text) {
        JOptionPane pane = new JOptionPane(text, JOptionPane.INFORMATION_MESSAGE);
        pane.putClientProperty("title", "Done");
        return pane;
    }

    static void shot(String name, JComponent page, JOptionPane dialog) throws Exception {
        BufferedImage img = render(page);
        if (dialog != null) {
            img = composite(img, dialog);
        }
        ImageIO.write(img, "png", new File(shots, name + ".png"));
    }

    static BufferedImage render(JComponent page) {
        BufferedImage img = new BufferedImage(W, H + BAR, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(45, 48, 56));
        g.fillRect(0, 0, W, BAR);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.drawString("University Library - Lending and Reservation System", 12, 20);
        page.setSize(W, H);
        layout(page);
        Graphics2D pg = (Graphics2D) g.create(0, BAR, W, H);
        page.paint(pg);
        pg.dispose();
        g.dispose();
        return img;
    }

    static BufferedImage composite(BufferedImage base, JOptionPane pane) {
        Dimension d = pane.getPreferredSize();
        int w = Math.max(d.width + 20, 320), h = d.height + 10;
        pane.setSize(w, h);
        layout(pane);
        Graphics2D g = base.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0, 0, 0, 35));
        g.fillRect(0, BAR, W, H);
        int x = (W - w) / 2, y = (H + BAR - h - BAR) / 2;
        g.setColor(new Color(45, 48, 56));
        g.fillRect(x, y, w, BAR);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.drawString((String) pane.getClientProperty("title"), x + 10, y + 20);
        Graphics2D pg = (Graphics2D) g.create(x, y + BAR, w, h);
        pg.setColor(UIManager.getColor("Panel.background"));
        pg.fillRect(0, 0, w, h);
        pane.printAll(pg);
        pg.dispose();
        g.setColor(new Color(30, 30, 30));
        g.setStroke(new BasicStroke(1));
        g.drawRect(x, y, w - 1, h + BAR - 1);
        g.dispose();
        return base;
    }

    static void layout(Component c) {
        if (c instanceof Container) {
            Container ct = (Container) c;
            if (ct instanceof JScrollPane) {
                Component view = ((JScrollPane) ct).getViewport().getView();
                if (view instanceof JTable && ((JScrollPane) ct).getColumnHeader() == null) {
                    ((JScrollPane) ct).setColumnHeaderView(((JTable) view).getTableHeader());
                }
            }
            ct.doLayout();
            for (Component child : ct.getComponents()) {
                layout(child);
            }
        }
    }
}
