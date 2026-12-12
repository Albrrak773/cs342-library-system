# /// script
# dependencies = ["python-docx==1.1.2"]
# ///
"""Builds Report/CS342 Project Report.docx from the screenshots and text below.

Run from the Project folder:  uv run dev/make_report.py
Then PDF:  soffice --headless --convert-to pdf --outdir Report "Report/CS342 Project Report.docx"
"""
from pathlib import Path

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

ROOT = Path(__file__).resolve().parent.parent
SHOTS = ROOT / "Screenshots"
OUT = ROOT / "Report" / "CS342 Project Report.docx"

doc = Document()
sec = doc.sections[0]
sec.page_width, sec.page_height = Cm(21), Cm(29.7)
for side in ("left_margin", "right_margin"):
    setattr(sec, side, Cm(2.2))
sec.top_margin = sec.bottom_margin = Cm(2)

styles = doc.styles
styles["Normal"].font.name = "Calibri"
styles["Normal"].font.size = Pt(11)
for name, size in (("Heading 1", 16), ("Heading 2", 13), ("Heading 3", 11.5)):
    styles[name].font.name = "Calibri"
    styles[name].font.size = Pt(size)
    styles[name].font.color.rgb = RGBColor(0x1F, 0x3A, 0x5F)


def shade(cell, hex_color):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), hex_color)
    tc_pr.append(shd)


def p(text="", bold=False, italic=False, size=None, align=None, space_after=6):
    para = doc.add_paragraph()
    add_runs(para, text, bold, italic, size)
    para.paragraph_format.space_after = Pt(space_after)
    if align:
        para.alignment = align
    return para


def add_runs(para, text, bold=False, italic=False, size=None):
    """**bold** and `code` inside text."""
    import re

    for part in re.split(r"(\*\*[^*]+\*\*|`[^`]+`)", text):
        if not part:
            continue
        if part.startswith("**"):
            run = para.add_run(part[2:-2])
            run.bold = True
        elif part.startswith("`"):
            run = para.add_run(part[1:-1])
            run.font.name = "Consolas"
            run.font.size = Pt(9.5)
        else:
            run = para.add_run(part)
            run.bold = bold
        run.italic = italic
        if size:
            run.font.size = Pt(size)


def bullets(items):
    for item in items:
        para = doc.add_paragraph(style="List Bullet")
        add_runs(para, item)
        para.paragraph_format.space_after = Pt(2)


def table(header, rows, widths=None, font=9.5):
    t = doc.add_table(rows=1, cols=len(header))
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, h in enumerate(header):
        cell = t.rows[0].cells[i]
        cell.text = ""
        add_runs(cell.paragraphs[0], h, bold=True, size=font)
        shade(cell, "DCE6F1")
    for row in rows:
        cells = t.add_row().cells
        for i, val in enumerate(row):
            cells[i].text = ""
            add_runs(cells[i].paragraphs[0], str(val), size=font)
    if widths:
        t.autofit = False
        grid = t._tbl.tblGrid
        for i, gc in enumerate(grid.findall(qn("w:gridCol"))):
            gc.set(qn("w:w"), str(int(widths[i] * 567)))
        for row in t.rows:
            for i, w in enumerate(widths):
                row.cells[i].width = Cm(w)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)
    return t


def figure(name, caption, width=15.5):
    path = SHOTS / f"{name}.png"
    assert path.exists(), path
    doc.add_picture(str(path), width=Cm(width))
    doc.paragraphs[-1].alignment = WD_ALIGN_PARAGRAPH.CENTER
    cap = p(caption, italic=True, size=9, align=WD_ALIGN_PARAGRAPH.CENTER, space_after=10)
    return cap


def code(text):
    para = doc.add_paragraph()
    run = para.add_run(text)
    run.font.name = "Consolas"
    run.font.size = Pt(8.5)
    para.paragraph_format.left_indent = Cm(0.5)
    para.paragraph_format.space_after = Pt(8)
    pPr = para._p.get_or_add_pPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:fill"), "F2F2F2")
    pPr.append(shd)


NEW_PAGE = [False]


def page_break():
    NEW_PAGE[0] = True


_add_heading = doc.add_heading


def heading(text, level=1):
    h = _add_heading(text, level=level)
    if NEW_PAGE[0]:
        h.paragraph_format.page_break_before = True
        NEW_PAGE[0] = False
    return h


doc.add_heading = heading


# ------------------------------------------------------------------ cover
p("Qassim University", bold=True, size=14, align=WD_ALIGN_PARAGRAPH.CENTER, space_after=0)
p("College of Computer  |  Department of Computer Science", size=11, align=WD_ALIGN_PARAGRAPH.CENTER, space_after=60)
p("CS342  Visual Programming", bold=True, size=16, align=WD_ALIGN_PARAGRAPH.CENTER, space_after=4)
p("Group Project Report", size=14, align=WD_ALIGN_PARAGRAPH.CENTER, space_after=30)
p("University Library Lending and Reservation System", bold=True, size=22,
  align=WD_ALIGN_PARAGRAPH.CENTER, space_after=6)
p("A Java Swing desktop application with an SQLite database", italic=True, size=12,
  align=WD_ALIGN_PARAGRAPH.CENTER, space_after=50)

t = table(["", ""], [
    ["Section", "6415 (Practical)"],
    ["Instructor", "Dr. Walid Karamti"],
    ["Semester", "First semester 1448 H (481)"],
    ["Submitted", "December 2026"],
], widths=[4, 9], font=11)
t.rows[0]._tr.getparent().remove(t.rows[0]._tr)

p("Team members", bold=True, size=12, align=WD_ALIGN_PARAGRAPH.CENTER, space_after=4)
table(["#", "Name", "Student ID", "Main part"], [
    ["1", "عبدالإله عبدالعزيز منصور البراك", "442106350", "Login, sign-up, validation and security"],
    ["2", "ابراهيم سليمان ابراهيم السكيتي", "452106906", "Database and library rules"],
    ["3", "سامر عبدالعزيز الحربي", "421108031", "Student and librarian screens, testing"],
], widths=[1, 6, 2.8, 5.7], font=11)
page_break()

# ------------------------------------------------------------------ contents
doc.add_heading("Contents", level=1)
for line in [
    "1. Application Overview",
    "2. GUI Elements",
    "3. Database Connection",
    "4. Exception Handling",
    "5. Testing and Validation",
    "6. Ethical and Responsible Use of APIs",
    "7. Team Contributions",
    "8. Conclusion and Future Improvements",
    "Appendix: How to Run",
]:
    p(line, space_after=2)
page_break()

# ------------------------------------------------------------------ 1 overview
doc.add_heading("1. Application Overview", level=1)
p("We built project 1 of the three proposed projects: a **University Library Lending and "
  "Reservation System**. It is a Java Swing desktop application connected to an SQLite database "
  "through JDBC. Librarians manage the book collection and loans at the desk. Students search "
  "the catalog, borrow and return books, and reserve a book when no copy is available. The system "
  "enforces the library's borrowing rules and stores every change in the database.")
p("We picked this project because its rules are clear to test (copy counts, loan limits, duplicate "
  "loans), and it covers all course topics: multiple screens with navigation, forms with input "
  "validation, tables, combo boxes, a list, a relational database, and exception handling.")

doc.add_heading("1.1 User roles", level=2)
table(["Role", "What the user can do"], [
    ["Student", "Sign up, log in, search and filter books, borrow, return, reserve an unavailable book, "
                "view active loans and full borrowing history, view and cancel reservations."],
    ["Librarian", "Log in with a library account, add / update / delete books, lend and return "
                  "books at the desk by student ID, view all active loans (overdue ones are marked), "
                  "and view all reservations by status."],
], widths=[3, 13.5])

doc.add_heading("1.2 Functional requirements coverage", level=2)
p("The project description lists seven functional requirement groups. The table below maps each "
  "requirement to where it is built.")
table(["#", "Requirement (from the description)", "How the application meets it"], [
    ["1", "User roles: librarian and student", "Separate students and librarians tables; after login "
     "MainFrame opens LibrarianPanel or StudentPanel. Librarian write actions also check the role in LibraryService."],
    ["2", "Add / update / delete books; record title, category, author and copy count",
     "Manage Books tab (form + JTable). Both total and available copies are stored for every book."],
    ["3", "Search and filter by title or category; borrow / return and view history; reserve when no copy is "
     "available", "Book Catalog tab (search field + category JComboBox), My Loans tab (Active / Full "
     "history), Reserve button, and My Reservations tab."],
    ["4", "Prevent borrowing with no copy; prevent duplicate active loans; limit of 3 active loans; "
     "update available copies", "LibraryService.borrowBook() checks all three rules before inserting "
     "the loan and decreasing available copies. returnBook() increases available copies."],
    ["5", "Tables: students, books, loans, reservations", "All four tables, plus a librarians "
     "table to keep staff accounts separate from student accounts (section 3)."],
    ["6", "GUI: catalog with JTable, JTextField, JComboBox; borrow/return form; loan history and "
     "reservation status screens", "Book Catalog tab, librarian Circulation form, My Loans, My "
     "Reservations (JList), Active Loans, and Reservations tabs."],
    ["7", "Exceptions: unavailable book / limit (error); duplicate loan / invalid student ID (warning); "
     "database failure (safe message)", "LibraryException carries the message and JOptionPane icon "
     "type (WARNING_MESSAGE or ERROR_MESSAGE), shown directly by the panels (section 4)."],
], widths=[0.8, 6.5, 9.2])

doc.add_heading("1.3 Program structure", level=2)
p("The source code has 13 classes organized into three clear parts:")
bullets([
    "**GUI screens**: `Main` (starts the app), `MainFrame` (the JFrame using CardLayout to swap pages), "
    "`LoginPanel`, `SignUpPanel`, `StudentPanel`, and `LibrarianPanel`.",
    "**Business logic**: `AuthService` (login and student sign-up), `LibraryService` (books, loans, "
    "reservations, and rules), `Validator` (input checks), and `LibraryException` (safe user messages).",
    "**Data and database**: `Database` (JDBC connection, tables, sample data, SHA-256 password hashing), "
    "and the two model classes `User` and `Book`.",
])

# ------------------------------------------------------------------ 2 GUI
page_break()
doc.add_heading("2. GUI Elements", level=1)
p("The application runs inside one window (`MainFrame`). Each screen is a JPanel inside a CardLayout, "
  "and buttons call methods on `MainFrame` to switch pages. The student and librarian screens organize "
  "their features in a JTabbedPane. Every control uses Swing listeners (ActionListener, "
  "ListSelectionListener, or ChangeListener).")

doc.add_heading("2.1 Login page", level=2)
figure("01 - Login page", "Figure 1. Login page")
table(["Element", "Type", "Purpose and event"], [
    ["Email", "JTextField", "Account email, checked with a regex when Log In is clicked."],
    ["Password", "JPasswordField", "Hidden password field. Pressing Enter also triggers login."],
    ["Log In", "JButton", "Checks credentials and opens the student or librarian screen, or shows an error."],
    ["Create a student account", "JButton", "Switches to the Sign Up page."],
    ["Status label", "JLabel", "Displays the latest login error in red below the fields."],
    ["Hint label", "JLabel", "Reminds librarians to use their assigned library account."],
], widths=[4, 3, 9.5])

doc.add_heading("2.2 Sign Up page", level=2)
figure("05 - Sign Up page", "Figure 2. Sign Up page")
table(["Element", "Type", "Purpose and event"], [
    ["Student ID", "JTextField", "Must be exactly 9 digits and not already registered."],
    ["Full name", "JTextField", "3 to 60 letters (Arabic or English, spaces allowed)."],
    ["Email", "JTextField", "Valid email format, not already registered."],
    ["Password, Confirm password", "JPasswordField", "Must meet the password policy and match."],
    ["Policy hint", "JLabel", "Shows the password rules on screen."],
    ["Create Account", "JButton", "Validates all fields, saves the student account, and returns to Login."],
    ["Back to Login", "JButton", "Clears the form and returns to the Login page."],
], widths=[4, 3, 9.5])

doc.add_heading("2.3 Student page", level=2)
figure("10 - Student home, Book Catalog tab", "Figure 3. Student page, Book Catalog tab")
table(["Element", "Type", "Purpose and event"], [
    ["Welcome heading", "JLabel", "Shows the logged-in student's name and ID."],
    ["Log Out", "JButton", "Returns to the Login page and clears the current session panel."],
    ["Tabs", "JTabbedPane", "Book Catalog, My Loans, My Reservations. Switching tabs reloads fresh data."],
    ["Title or author", "JTextField", "Search box. Pressing Enter or clicking Search filters the table."],
    ["Category", "JComboBox", "Filters the catalog by category (\"All\" shows every book)."],
    ["Search / Show All", "JButton", "Runs the search or resets the search box and category filter."],
    ["Catalog table", "JTable", "Shows Book ID, Title, Author, Category, Available, and Total copies."],
    ["Borrow / Reserve Selected Book", "JButton", "Borrows or reserves the selected row."],
    ["Loan count", "JLabel", "Shows \"You have N of 3 books borrowed\" (green, or red at the limit)."],
    ["Show", "JComboBox", "My Loans tab: switches between Active loans and Full history."],
    ["Loans table", "JTable", "Shows Loan ID, Book ID, Title, Borrowed, Due, and Status."],
    ["Return Selected Book", "JButton", "Asks for Yes/No confirmation, then returns the selected loan."],
    ["Reservations list", "JList", "Displays each reservation with its current status."],
    ["Cancel Selected Reservation", "JButton", "Asks for confirmation, then marks the reservation CANCELLED."],
], widths=[4, 3, 9.5])
figure("21 - My Loans, full borrowing history", "Figure 4. My Loans tab, full history")
figure("19 - My Reservations (JList), status WAITING", "Figure 5. My Reservations tab (JList)")

doc.add_heading("2.4 Librarian page", level=2)
figure("23 - Librarian home, Manage Books tab", "Figure 6. Librarian page, Manage Books tab")
table(["Element", "Type", "Purpose and event"], [
    ["Title, Author, Total copies", "JTextField", "Book details. Clicking a table row fills these fields."],
    ["Category", "JComboBox", "Selects the book category from the predefined list."],
    ["Add / Update / Delete / Clear Form", "JButton", "Manages books. Delete asks for confirmation."],
    ["Books table", "JTable", "Lists all books with available and total copies."],
    ["Student ID", "JTextField", "Circulation tab: 9-digit student ID at the desk."],
    ["Book", "JComboBox", "Circulation tab: book to lend or return."],
    ["Lend Book / Return Book", "JButton", "Lends a book to the student or records a return."],
    ["Circulation status", "JLabel", "Shows the last desk action result in green or error in red."],
    ["Student ID filter, Filter, Show All", "JTextField, JButton", "Active Loans tab: filter by one student or show all."],
    ["Active loans table", "JTable", "Lists all active loans with due dates and On time / Overdue status."],
    ["Status", "JComboBox", "Reservations tab: filter by All, WAITING, READY, COMPLETED, or CANCELLED."],
    ["Reservations table", "JTable", "Lists all reservations with student ID, title, date, and status."],
], widths=[4.5, 3, 9])
figure("30 - Sara returns Computer Graphics at the desk", "Figure 7. Circulation tab (borrow / return form)")
figure("32 - Active Loans, with overdue loans marked", "Figure 8. Active Loans tab")

# ------------------------------------------------------------------ 3 database
page_break()
doc.add_heading("3. Database Connection", level=1)
doc.add_heading("3.1 Technology", level=2)
p("We used **SQLite** with the Java **JDBC API** (`java.sql`). SQLite saves the entire database "
  "in one local file, `library.db`, so no external database server needs to be installed. The "
  "SQLite JDBC driver (`lib/sqlite-jdbc.jar`, version 3.47.1.0) is included in the classpath.")
p("All connection setup lives in `Database.java`. Each method opens a connection inside a "
  "try-with-resources block so connections are closed automatically. Foreign key checks are "
  "enabled on every connection:")
code('private static final String URL = "jdbc:sqlite:library.db";\n\n'
     'public static Connection getConnection() throws SQLException {\n'
     '    Connection conn = DriverManager.getConnection(URL);\n'
     '    try (Statement st = conn.createStatement()) {\n'
     '        st.execute("PRAGMA foreign_keys = ON");\n'
     '    }\n'
     '    return conn;\n'
     '}')
p("On startup, `Database.initialize()` creates the five tables if they do not exist. If the "
  "`books` table is empty, it inserts sample books, one librarian account, two student accounts, "
  "and five sample loans. If opening the database fails, the app displays a safe error message and exits.")

doc.add_heading("3.2 Tables", level=2)
table(["Table", "Columns", "Notes"], [
    ["students", "student_id (PK, 9 digits), full_name, email (unique), password_hash, salt, created_on",
     "Registered students. Passwords are stored as salted SHA-256 hashes."],
    ["librarians", "librarian_id (PK), full_name, email (unique), password_hash, salt",
     "Staff accounts created by the library, separate from student sign-up."],
    ["books", "book_id (PK), title, author, category, total_copies, available_copies",
     "CHECK: 0 <= available_copies <= total_copies."],
    ["loans", "loan_id (PK), student_id (FK), book_id (FK), borrowed_on, due_on, returned_on",
     "Active while returned_on is NULL. Due 14 days after borrowing."],
    ["reservations", "reservation_id (PK), student_id (FK), book_id (FK), reserved_on, status",
     "status is WAITING, READY, COMPLETED, or CANCELLED (CHECK)."],
], widths=[2.6, 8.4, 5.5])

doc.add_heading("3.3 Safe queries and transactions", level=2)
p("Every SQL statement uses a **PreparedStatement** with `?` placeholders so user input is bound "
  "as data and cannot break out into SQL (preventing SQL injection). Example from `AuthService`:")
code('String sql = "SELECT student_id, full_name, password_hash, salt FROM students WHERE email = ?";\n'
     'try (PreparedStatement ps = conn.prepareStatement(sql)) {\n'
     '    ps.setString(1, email);\n'
     '    try (ResultSet rs = ps.executeQuery()) { ... }\n'
     '}')
p("Operations that modify multiple tables run inside a **transaction** (`conn.setAutoCommit(false)`, "
  "`conn.commit()`, and `conn.rollback()` on error). For example, borrowing inserts a loan row, "
  "decreases `available_copies`, and updates any matching reservation to `COMPLETED` as one unit.")

doc.add_heading("3.4 Borrowing and reservation rules", level=2)
code('// LibraryService.borrowBook()\n'
     'if (hasActiveLoan(conn, studentId, bookId))\n'
     '    throw LibraryException.warning("This student already has an active loan of this book.");\n'
     'int active = activeLoansForStudent(conn, studentId);\n'
     'if (active >= MAX_ACTIVE_LOANS)\n'
     '    throw LibraryException.error("Borrowing limit reached: ...");\n'
     '// copies held for other students\' READY reservations do not count\n'
     'int available = getAvailableCopies(conn, bookId, studentId);\n'
     'if (available <= 0)\n'
     '    throw LibraryException.error("This book is unavailable: ...");')
p("When a book has no available copies, a student can reserve it (status `WAITING`). When a copy "
  "is returned, `available_copies` increases by 1 and the oldest `WAITING` reservation for that "
  "book changes to `READY` so the student sees it is available to borrow. That copy is held for "
  "them: other students (and the librarian lending at the desk) cannot borrow it, and the catalog "
  "does not count it as available. Once the student borrows the book, their reservation status "
  "changes to `COMPLETED`.")

# ------------------------------------------------------------------ 4 exceptions
page_break()
doc.add_heading("4. Exception Handling", level=1)
p("Validation and rule violations throw a custom `LibraryException` carrying a user-friendly "
  "message and a `JOptionPane` message type (`WARNING_MESSAGE` for input mistakes the user can "
  "fix, or `ERROR_MESSAGE` for blocked actions and database errors). Panels catch `LibraryException` "
  "and call `JOptionPane.showMessageDialog(...)`. Any `SQLException` is caught in the service "
  "classes, logged to `System.err` for debugging, and converted by `Database.databaseError()` into "
  "a general error message without SQL or file path details. Numeric input catches "
  "`NumberFormatException`.")
table(["#", "Scenario", "Where it is detected", "Message shown", "Type"], [
    ["E1", "Invalid email format", "Validator.email() (regex)", "Please enter a valid email address...", "Warning"],
    ["E2", "Wrong email or password", "AuthService.login()", "Invalid email or password. Attempt 1 of 3.", "Error"],
    ["E3", "3 failed login attempts", "AuthService.login()", "...Login is locked for 30 seconds...", "Error"],
    ["E4", "Password too short / weak", "Validator.newPassword()",
     "Password must be at least 8 characters... / must contain an uppercase letter...", "Warning"],
    ["E5", "Passwords do not match", "Validator.newPassword()", "The two passwords do not match.", "Warning"],
    ["E6", "Student ID not 9 digits", "Validator.studentId()", "Student ID must be exactly 9 digits.", "Warning"],
    ["E7", "Name with digits or too short", "Validator.fullName()", "Full name must be 3 to 60 letters...", "Warning"],
    ["E8", "Email or student ID already registered", "AuthService.register()",
     "This email is already registered... / An account with this student ID already exists.", "Warning"],
    ["E9", "Book unavailable (0 copies, or the copy is held for a READY reservation)", "LibraryService.borrowBook()",
     "This book is unavailable... / ...held for a student who reserved it.", "Error"],
    ["E10", "Borrowing limit (3) reached", "LibraryService.borrowBook()", "Borrowing limit reached...", "Error"],
    ["E11", "Duplicate active loan", "LibraryService.borrowBook()", "...already has an active loan of this book.", "Warning"],
    ["E12", "Unregistered student ID at the desk", "LibraryService.checkRegisteredStudent()",
     "No student is registered with ID ...", "Warning"],
    ["E13", "Reserving an available / already reserved / borrowed book",
     "LibraryService.reserveBook()", "A copy is available now... / You have already reserved this book.", "Warning"],
    ["E14", "Copies not a number, or outside 0-99", "Validator.copies() (NumberFormatException)",
     "Total copies must be a whole number...", "Warning"],
    ["E15", "Required field empty", "Validator.requireText()", "Title is required.", "Warning"],
    ["E16", "Total copies below active loans; deleting a book on loan", "LibraryService",
     "Total copies cannot be less than...", "Warning"],
    ["E17", "No row selected for Borrow, Return, Update, Delete, Cancel", "Panels",
     "Please select a book in the table first.", "Warning"],
    ["E18", "Returning a loan already marked returned", "StudentPanel / LibraryService",
     "This book has already been returned.", "Warning"],
    ["E19", "Database cannot be opened or updated", "Database.databaseError()",
     "The library database is not available right now. Your change was not saved...", "Error"],
    ["E20", "A student calls a librarian action (or reverse)", "LibraryService role checks",
     "Only a librarian can do this.", "Error"],
], widths=[1, 4, 3.8, 5.7, 1.9], font=8.5)
figure("15 - Fourth loan refused, limit of 3 reached (error)", "Figure 9. Borrowing limit reached (E10)")
figure("07 - Sign Up with a weak password (password policy)", "Figure 10. Password policy (E4)")
figure("35 - Database failure, a safe message with no technical details",
       "Figure 11. Database failure: safe message with no SQL, table names, or file paths (E19)")

# ------------------------------------------------------------------ 5 testing
page_break()
doc.add_heading("5. Testing and Validation", level=1)
p("We tested all user flows, input checks, borrowing constraints, role checks, and database error "
  "handling against a fresh copy of `library.db` using the sample accounts. Each test case below "
  "was verified and captured in the `Screenshots/` folder.")
table(["ID", "Test", "Expected result", "Result", "Shot"], [
    ["T1", "Log in with \"ahmed@qu\"", "Warning: invalid email format", "Pass", "02"],
    ["T2", "Log in with a wrong password", "Error: Invalid email or password, attempt 1 of 3", "Pass", "03"],
    ["T3", "Three wrong passwords, then the right one", "Locked for 30 s; next attempt also refused", "Pass", "04"],
    ["T4", "Log in with an unknown email", "Same generic error as a wrong password", "Pass", "-"],
    ["T5", "Sign up with an 8-digit ID", "Warning: exactly 9 digits", "Pass", "06"],
    ["T6", "Sign up with \"faisal123\" / \"short\" / mismatched passwords", "Password policy warnings", "Pass", "07"],
    ["T7", "Sign up with a registered email or ID", "Warning: already registered", "Pass", "08"],
    ["T8", "Sign up with valid data", "Account created; returns to Login; can log in", "Pass", "09"],
    ["T9", "Filter catalog by Mathematics; search \"clean\"", "3 books; 1 book", "Pass", "11, 12"],
    ["T10", "Borrow Clean Code (1 copy)", "Success; available drops to 0; count shows 3 of 3", "Pass", "13"],
    ["T11", "Borrow a book already on loan to the same student", "Warning: duplicate active loan", "Pass", "14"],
    ["T12", "Borrow a 4th book", "Error: borrowing limit reached", "Pass", "15"],
    ["T13", "Borrow a book with 0 available copies", "Error: book unavailable", "Pass", "16"],
    ["T14", "Reserve it; reserve it again; reserve an available book", "Reserved; duplicate warning; "
     "\"borrow instead\" warning", "Pass", "17, 18"],
    ["T15", "Return a loan (with confirmation); view full history", "Returned; active count drops to 2", "Pass", "21, 22"],
    ["T16", "Add a book with copies \"three\", \"150\", empty title", "Number, range, and required warnings", "Pass", "24"],
    ["T17", "Add, update, and delete a book", "Each succeeds and table refreshes", "Pass", "25"],
    ["T18", "Set total copies below active loans; delete a book on loan", "Warnings, nothing changed", "Pass", "26, 27"],
    ["T19", "Desk: student ID \"4411-0002\"; unregistered ID", "Validation and not-found warnings", "Pass", "28, 29"],
    ["T20", "Desk return of a reserved book", "Available copy restored; reservation becomes READY", "Pass", "30, 31"],
    ["T21", "Reserving student borrows the returned book", "Success; reservation becomes COMPLETED", "Pass", "34"],
    ["T22", "Filter active loans by \"abc\" and by a valid ID", "Warning; then only that student's loans", "Pass", "33"],
    ["T23", "Search for \"' OR 1=1 --\" and login with SQL injection text", "Treated as plain text / rejected", "Pass", "-"],
    ["T24", "Student calls addBook(); librarian calls reserveBook()", "Refused by role check", "Pass", "-"],
    ["T25", "Inspect password_hash in library.db", "Stored as 44-character SHA-256 Base64 hash", "Pass", "-"],
    ["T26", "Database file replaced by a folder, then Add Book", "Safe error message without SQL details", "Pass", "35"],
], widths=[1.1, 5.6, 6.3, 1.2, 1.6], font=8.5)
figure("31 - Reservations tab, Faisal's reservation is READY",
       "Figure 12. T20: after Sara returns the book, Faisal's reservation becomes READY")
figure("34 - Faisal borrowed the returned copy, reservation COMPLETED",
       "Figure 13. T21: after Faisal borrows the book, the reservation is COMPLETED")

# ------------------------------------------------------------------ 6 ethics
page_break()
doc.add_heading("6. Ethical and Responsible Use of APIs", level=1)
p("The application uses three standard Java APIs: **Swing** for the interface, **JDBC** (`java.sql`) "
  "for database access, and **MessageDigest / SecureRandom** (`java.security`) for password hashing. "
  "Because the system stores student IDs, names, emails, and borrowing records, we apply privacy, "
  "security, and safe error-handling practices throughout the code.")

doc.add_heading("6.1 Privacy", level=2)
bullets([
    "**Minimal data collection.** We store only what the library needs: student ID, full name, email, "
    "and salted password hash. No phone numbers or national IDs are stored.",
    "**Minimal exposure.** Students only see their own loans and reservations (queries filter by the "
    "logged-in student ID). Librarian screens show student ID and full name only, never student emails "
    "or password hashes.",
    "**No account enumeration.** Login shows the same error message for a wrong email and a wrong "
    "password, so the form does not reveal which emails are registered.",
])

doc.add_heading("6.2 Security", level=2)
bullets([
    "**Salted password hashing.** Plain passwords are never saved in `library.db`. `Database.hashPassword()` "
    "combines a random 16-byte salt (`SecureRandom`) with the password and hashes it with SHA-256 "
    "(`MessageDigest`). Two users with the same password get different hashes.",
    "**SQL injection protection.** Every query uses `PreparedStatement` with `?` parameters. Entering "
    "`' OR 1=1 --` in the search bar or login field is treated strictly as text (test T23).",
    "**Failed-login lock.** After 3 wrong password attempts, login for that email is locked for 30 seconds.",
    "**Role-based access.** Librarian accounts cannot be created through the sign-up screen. Librarian "
    "operations check `user.isLibrarian()` inside `LibraryService` as well as in the GUI (test T24).",
])

doc.add_heading("6.3 Data handling and integrity", level=2)
bullets([
    "**Transactions.** Multi-table updates (borrowing, returning, deleting a book) run with "
    "`setAutoCommit(false)`, `commit()`, and `rollback()` so copy counts and loan rows stay in sync.",
    "**Database constraints.** Primary keys, foreign keys (`PRAGMA foreign_keys = ON`), UNIQUE emails, "
    "and CHECK constraints enforce valid data even at the database level.",
    "**Resource cleanup.** Every `Connection`, `PreparedStatement`, and `ResultSet` is opened in "
    "try-with-resources so handles are never leaked.",
    "**Safe deletion.** Books with active loans cannot be deleted, and deletion asks for confirmation first.",
])

doc.add_heading("6.4 Error handling and validation", level=2)
bullets([
    "All user input is validated before touching the database: email regex, password policy, 9-digit "
    "student ID, name characters, required fields, and numeric copy counts (section 4).",
    "Expected errors show clear warning or error dialogs telling the user what went wrong.",
    "Unexpected `SQLException` errors show a short safe message in the GUI while printing the technical "
    "details only to `System.err`, avoiding exposure of table names, SQL text, or file paths.",
])

doc.add_heading("6.5 Third-party driver", level=2)
p("The only external library is `sqlite-jdbc` (Apache 2.0 open-source license), bundled in `lib/`. "
  "All sample accounts and loans in `library.db` are fictional test data.")

# ------------------------------------------------------------------ 7 team
page_break()
doc.add_heading("7. Team Contributions", level=1)
p("Each team member owned one part of the system and presents their work in the discussion:")
table(["Member", "Part", "Files", "Presents in the demo"], [
    ["عبدالإله عبدالعزيز منصور البراك\n442106350", "Login, sign-up, validation, security, exception handling",
     "LoginPanel, SignUpPanel, AuthService, Validator, LibraryException",
     "Sign up and login validation, password hashing, login lock, API ethics"],
    ["ابراهيم سليمان ابراهيم السكيتي\n452106906", "Database and library rules",
     "Database, LibraryService, Book, User, library.db, schema.sql",
     "Tables and JDBC connection, borrow/return/reserve rules, transactions, DB failure"],
    ["سامر عبدالعزيز الحربي\n421108031", "Student and librarian screens, navigation, testing",
     "Main, MainFrame, StudentPanel, LibrarianPanel, screenshots and test cases",
     "Screen layouts, CardLayout navigation, book management, test verification"],
], widths=[4.2, 3.3, 4.5, 4.5], font=9)

# ------------------------------------------------------------------ 8 conclusion
doc.add_heading("8. Conclusion and Future Improvements", level=1)
p("The application covers all requirements of the CS342 project description: a Java Swing GUI "
  "with navigation and event handling, SQLite database integration through JDBC, input validation, "
  "borrowing and reservation rules, and safe exception handling.")
p("Possible future improvements include:")
bullets([
    "Due-date reminders and overdue fine tracking.",
    "An expiration window for READY reservations before moving to the next student in line.",
    "Password reset and an admin screen for adding librarian accounts.",
    "A shared client-server database (such as MySQL) so multiple library desks can connect at once.",
])

# ------------------------------------------------------------------ appendix
doc.add_heading("Appendix: How to Run", level=1)
p("Requirements: JDK 8 or newer. On Windows double-click `run.bat`; on Linux or macOS run "
  "`./run.sh`. Or run from the project folder:")
code('javac -d out src/*.java\n'
     'java -cp "out:lib/sqlite-jdbc.jar" Main     (Linux / macOS)\n'
     'java -cp "out;lib\\sqlite-jdbc.jar" Main     (Windows)')
table(["Account", "Email", "Password"], [
    ["Librarian", "librarian@qu.edu.sa", "Library@2026"],
    ["Student (Ahmed)", "441100001@qu.edu.sa", "Student@2026"],
    ["Student (Sara)", "441100002@qu.edu.sa", "Student@2026"],
], widths=[4, 6, 4])
p("See README.txt for NetBeans and IntelliJ IDEA setup instructions.")

# page numbers in the footer
footer = sec.footer.paragraphs[0]
footer.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = footer.add_run()
for tag, text in (("begin", None), (None, "PAGE"), ("end", None)):
    if tag:
        el = OxmlElement("w:fldChar")
        el.set(qn("w:fldCharType"), tag)
    else:
        el = OxmlElement("w:instrText")
        el.set(qn("xml:space"), "preserve")
        el.text = text
    run._r.append(el)

OUT.parent.mkdir(exist_ok=True)
doc.save(OUT)
print("saved", OUT)
