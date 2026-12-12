CS342 Visual Programming - Group Project
University Library Lending and Reservation System (Java Swing + SQLite)

Section 6415. Project 1 of the three proposed projects.


FOLDER CONTENTS
  src/              Java source code (default package, 13 files)
      Main.java             Starts the program: opens the database, shows MainFrame.
      MainFrame.java        Main JFrame using CardLayout to switch between pages.
      LoginPanel.java       Login screen.
      SignUpPanel.java      Student sign-up screen.
      StudentPanel.java     Student home: Book Catalog, My Loans, My Reservations tabs.
      LibrarianPanel.java   Librarian home: Manage Books, Circulation, Active Loans, Reservations tabs.
      AuthService.java      Sign-up and login (password verification, 30s lock after 3 failed attempts).
      LibraryService.java   Library rules and JDBC queries for books, loans, and reservations.
      Database.java         JDBC connection, table setup, sample data, SHA-256 password hashing.
      Validator.java        Input checks (email regex, password policy, 9-digit student ID, copies).
      LibraryException.java Custom exception with a safe message and JOptionPane icon type.
      User.java, Book.java  Simple data classes.
  lib/sqlite-jdbc.jar  SQLite JDBC driver (version 3.47.1.0).
  library.db        Database with sample data (auto-created on first run if deleted).
  schema.sql        SQL dump of library.db for reference.
  Screenshots/      Application screenshots for every tested case.
  Report/           Project report (DOCX and PDF).
  run.sh, run.bat   Compile and run scripts.


SAMPLE ACCOUNTS
  Librarian   librarian@qu.edu.sa    Library@2026
  Student     441100001@qu.edu.sa    Student@2026   (Ahmed, 2 active loans)
  Student     441100002@qu.edu.sa    Student@2026   (Sara, has the only copy of Computer Graphics)
  Or create a new student account from the login screen.


HOW TO COMPILE AND RUN (JDK 8 or newer)
Windows: double-click run.bat.  Linux/macOS: ./run.sh
Or from a terminal in this folder:

    javac -d out src/*.java
    java -cp "out:lib/sqlite-jdbc.jar" Main          (Linux / macOS)
    java -cp "out;lib\sqlite-jdbc.jar" Main          (Windows)

Run from this folder so library.db is found in the working directory.
On Java 24+, SQLite JDBC prints a harmless "restricted method" warning; add
--enable-native-access=ALL-UNNAMED after "java" to silence it.

NetBeans: New Project > Java with Ant > Java Application (untick "Create Main Class").
  Copy the files from src/ into the project's src folder. Right-click Libraries >
  Add JAR/Folder > lib/sqlite-jdbc.jar. Copy library.db into the project folder. Run Main.
IntelliJ IDEA: Open this folder. File > Project Structure > Modules: mark src as
  Sources. Libraries > + > Java > lib/sqlite-jdbc.jar. Run Main.


WHAT EACH ROLE CAN DO
  Student     Search and filter books by title/author and category, borrow, reserve an
              unavailable book, return, view active loans or full history, view and cancel
              reservations.
  Librarian   Add / update / delete books, lend and return books at the desk by student ID,
              view all active loans (overdue marked) and filter by student ID, view all
              reservations by status.


LIBRARY RULES (enforced in LibraryService)
  - Unavailable book (0 available copies): borrowing is refused with an error; student can reserve.
  - Duplicate active loan of the same book by the same student is refused with a warning.
  - Maximum 3 active loans per student (error when limit is reached).
  - Borrowing reduces available_copies by 1; returning increases it by 1.
  - Returning a book marks the oldest WAITING reservation for that book as READY.
  - Total copies cannot be lowered below the number of copies currently on loan, and a book
    with active loans cannot be deleted.


VALIDATION AND ERROR HANDLING
  Every issue is shown in a JOptionPane dialog (warning for fixable input mistakes, error for
  blocked actions or database errors).
  - Email must match a regex (name@domain.tld).
  - Password: at least 8 characters with uppercase, lowercase, digit, and symbol; confirm must match.
  - Student ID: exactly 9 digits, and must be registered at the librarian desk.
  - Full name: 3-60 letters. Title and author required. Copies: integer 0-99.
  - Wrong email or password: "Invalid email or password" (never reveals which one failed).
    After 3 wrong attempts, login for that email is locked for 30 seconds.
  - Database error: safe general message in GUI; technical details printed only to stderr.


SECURITY AND PRIVACY
  - Passwords are stored as salted SHA-256 hashes (never plain text).
  - Every SQL query uses PreparedStatement with ? placeholders (no SQL injection).
  - Librarian screens show student ID and name only, never emails or passwords.
  - Librarian actions verify user.isLibrarian() in LibraryService as well as in the GUI.
  - Error dialogs never expose SQL, table names, or file paths.
