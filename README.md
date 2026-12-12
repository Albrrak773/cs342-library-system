# University Library Lending and Reservation System

CS342 Visual Programming group project (Section 6415, Qassim University). A Java Swing desktop app backed by SQLite over JDBC.

## Team

| Member | Student ID | Part |
|---|---|---|
| عبدالإله عبدالعزيز منصور البراك | 442106350 | Login, sign-up, validation, security |
| ابراهيم سليمان ابراهيم السكيتي | 452106906 | Database and library rules |
| سامر عبدالعزيز الحربي | 421108031 | Student and librarian screens, testing |

See [Team Split and Demo Guide.md](Team%20Split%20and%20Demo%20Guide.md) for the week 18 presentation walkthrough.

## How to run

Requires JDK 8 or newer. Run from the repo root so `library.db` is found in the current directory.

- **Windows:** double-click `run.bat`
- **Linux / macOS:** `./run.sh`

Or compile and run manually:

```bash
mkdir -p out
javac -d out src/*.java

# Linux / macOS
java -cp "out:lib/sqlite-jdbc.jar" Main

# Windows
java -cp "out;lib\sqlite-jdbc.jar" Main
```

On Java 24+, SQLite JDBC prints a harmless restricted-method warning. Pass `--enable-native-access=ALL-UNNAMED` after `java` to silence it.

**NetBeans:** New Project > Java with Ant > Java Application (untick "Create Main Class"). Copy `src/` into the project's `src` folder, right-click Libraries > Add JAR/Folder > `lib/sqlite-jdbc.jar`, copy `library.db` into the project root, and run `Main`.

**IntelliJ IDEA:** Open this folder. In Project Structure > Modules, mark `src` as Sources, add `lib/sqlite-jdbc.jar` under Libraries, and run `Main`.

## Sample accounts

| Role | Email | Password | Notes |
|---|---|---|---|
| Librarian | `librarian@qu.edu.sa` | `Library@2026` | Staff account |
| Student (Ahmed) | `441100001@qu.edu.sa` | `Student@2026` | 2 active loans |
| Student (Sara) | `441100002@qu.edu.sa` | `Student@2026` | Holds the only copy of Computer Graphics |

You can also register a new student account from the login screen. Delete `library.db` and run once to reset to fresh sample data.

## Screenshots

| Login | Student Catalog | Librarian Manage Books |
|---|---|---|
| ![Login](Screenshots/01%20-%20Login%20page.png) | ![Catalog](Screenshots/10%20-%20Student%20home%2C%20Book%20Catalog%20tab.png) | ![Librarian](Screenshots/23%20-%20Librarian%20home%2C%20Manage%20Books%20tab.png) |

All 35 screenshots live in [`Screenshots/`](Screenshots/) and the full report is in [`Report/`](Report/).

## Project layout

```text
src/
  Main.java             Opens the database and launches MainFrame
  MainFrame.java        Main JFrame with CardLayout page switching
  LoginPanel.java       Login screen
  SignUpPanel.java      Student sign-up screen
  StudentPanel.java     Book Catalog, My Loans, and My Reservations tabs
  LibrarianPanel.java   Manage Books, Circulation, Active Loans, and Reservations tabs
  AuthService.java      Login, registration, and 3-attempt lockout
  LibraryService.java   Library rules and JDBC queries
  Database.java         SQLite connection, schema creation, sample data, SHA-256 hashing
  Validator.java        Email regex, password policy, 9-digit student ID, copy count checks
  LibraryException.java Custom exception with safe message and JOptionPane icon type
  User.java             Logged-in user model
  Book.java             Book model and category list
lib/sqlite-jdbc.jar     SQLite JDBC driver (3.47.1.0)
library.db              SQLite database with sample data
schema.sql              SQL dump of library.db
Report/                 Project report (DOCX and PDF)
Screenshots/            35 UI and test screenshots
dev/                    Local report builder (make_report.py) and headless check script (Harness.java)
```

## Features and rules

- **Student:** search by title or author, filter by category, borrow and return books, view active loans or full history, reserve unavailable books, and cancel reservations.
- **Librarian:** add, update, and delete books, lend and return books at the desk by student ID, view active loans (overdue rows marked) with student ID filtering, and view reservations by status.
- **Borrowing constraints:** maximum 3 active loans per student, no duplicate active loan of the same book, no borrowing when `available_copies == 0`. Returning a book increments `available_copies` and moves the oldest `WAITING` reservation to `READY`. That copy is then held for the student who reserved it: nobody else can borrow it (also not at the librarian's desk), and the catalog's Available column does not count it.
- **Security and validation:** salted SHA-256 password hashes, `PreparedStatement` for every query, 30-second lock after 3 failed login attempts, role checks in `LibraryService`, and safe error dialogs that hide SQL and file paths.
