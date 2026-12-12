# Team split and demo guide (not part of the submission)

Each member owns one part of the project and demos it in week 18. The lecturer may ask you to run
error cases live and ask general questions (like "how does this method work?" or "how would you
improve it?"). Before the demo, delete `library.db` and run once so the sample data is fresh.

## Member 1 — عبدالإله عبدالعزيز منصور البراك (442106350): login, sign-up, validation, security

Files: `LoginPanel`, `SignUpPanel`, `AuthService`, `Validator`, `LibraryException`.

Show live:
1. Log in with `ahmed@qu` -> invalid email warning (`Validator.email`).
2. Wrong password three times -> "Attempt 1 of 3", then locked for 30 s (`AuthService.login`).
3. Sign up with an 8-digit ID, weak password `faisal123`, mismatched passwords, duplicate email -> warnings.
4. Sign up properly, then log in with the new account.

Be ready to explain:
- **Password hashing**: `Database.hashPassword()` combines a random 16-byte salt with the password and hashes it with SHA-256 (`MessageDigest`). Plain passwords are never stored in `library.db`, and two users with the same password get different hashes.
- **Same error for wrong email and wrong password**: avoids revealing which emails are registered.
- **Custom exception (`LibraryException`)**: stores the message and `JOptionPane.WARNING_MESSAGE` or `ERROR_MESSAGE` so panels show the right dialog icon cleanly.

## Member 2 — ابراهيم سليمان ابراهيم السكيتي (452106906): database and library rules

Files: `Database`, `LibraryService`, `Book`, `User`, `library.db`, `schema.sql`.

Show live:
1. Open `schema.sql` (or `library.db`): the 5 tables and hashed passwords.
2. As Ahmed (2 loans): borrow Clean Code (now 3 of 3), try Java again (duplicate warning), try a 4th book (limit error).
3. As a new student: try borrowing Computer Graphics (unavailable error), then reserve it (`WAITING`).
4. As the librarian in Circulation: return Computer Graphics for `441100002` -> the reservation becomes `READY` and the copy is held for that student: Available stays 0, and lending it to Sara again is refused ("held for a student who reserved it"). Only the student who reserved it can borrow it.

Be ready to explain:
- **JDBC connection**: `DriverManager.getConnection("jdbc:sqlite:library.db")` with `PRAGMA foreign_keys = ON`. Every query uses try-with-resources to close connections cleanly.
- **PreparedStatement**: `?` placeholders keep user input separate from SQL so SQL injection cannot happen.
- **Transactions**: `setAutoCommit(false)`, `commit()`, `rollback()` ensure inserting a loan and updating `available_copies` happen together or not at all.

## Member 3 — سامر عبدالعزيز الحربي (421108031): screens, navigation, testing

Files: `Main`, `MainFrame`, `StudentPanel`, `LibrarianPanel`, `Screenshots/`.

Show live:
1. Navigation: Login -> Sign Up -> Back to Login -> log in -> Log Out (`CardLayout` in `MainFrame`).
2. Student tabs: search `"clean"`, filter by category (`JComboBox`), My Loans (Active vs Full history), My Reservations (`JList`).
3. Librarian: click a row to populate the form (`ListSelectionListener`), test invalid copies `"three"` (warning), add/update/delete a book, try setting Computer Graphics copies to 0 (refused).
4. Active Loans: show Overdue status and filter by `441100001`.

Be ready to explain:
- **Event handling**: buttons and combo boxes use `ActionListener`, the books table uses `ListSelectionListener`, and `JTabbedPane` uses `ChangeListener` to refresh each tab when opened.
- **Separation**: panels handle Swing layout, events, and `JOptionPane` dialogs, while `AuthService` and `LibraryService` handle SQL and rules.

## If asked "what would you improve?"
Due-date reminders and overdue fines, an expiry timer on READY reservations, password reset, and moving from SQLite to MySQL for multiple library desks.
