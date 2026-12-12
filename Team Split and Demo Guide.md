# Team guide: how our library system works (not part of the submission)

In the week 18 discussion the lecturer asks whatever they want, so there is no script to follow.
This guide teaches the whole system. Read section 1 even if you read nothing else.

Sample accounts (in a fresh `library.db`):

| Who | Email | Password | Starts with |
|---|---|---|---|
| Librarian | `librarian@qu.edu.sa` | `Library@2026` | - |
| Ahmed (441100001) | `441100001@qu.edu.sa` | `Student@2026` | 2 active loans (Algorithms, Java), 1 returned |
| Sara (441100002) | `441100002@qu.edu.sa` | `Student@2026` | the only copy of Computer Graphics, and Physics (overdue) |

Delete `library.db` and run the app once to get this fresh data back.

---

## 1. What we built, in plain words

A desktop app for a university library. It has two kinds of users:

- **Students** sign up themselves. They browse and search the catalog, borrow and return books,
  see their loans and history, and reserve books that have no free copy.
- **The librarian** has an account the library created (there is no librarian sign-up). The
  librarian adds, edits and deletes books, lends and returns books at the desk by student ID, sees
  every active loan (with overdue ones marked), and sees every reservation.

Everything happens in one window. The screen changes depending on who logs in.

### The main flow, end to end

1. **Sign up.** A student enters a 9-digit student ID, full name, email, password and confirmation.
   The ID must be 9 digits, the name 3–60 letters, the email a valid format, and the password at
   least 8 characters with an uppercase letter, a lowercase letter, a digit and a symbol. The ID and
   email can't already be registered.
2. **Log in.** Email and password. The app checks students first, then librarians, and opens the
   right home screen. A wrong email or a wrong password gives the same message, "Invalid email or
   password.", so nobody can find out which emails exist. There is no lockout.
3. **Browse and search.** The Book Catalog tab lists every book with its available and total copies.
   The student can search by title or author and filter by category.
4. **Borrow.** The student selects a book and clicks Borrow. The app checks three rules in this
   order:
   - no **duplicate loan**: a student can't borrow a book they already have;
   - the **3-loan limit**: at most 3 books at a time;
   - a **free copy** must exist. A copy held for another student's reservation doesn't count.

   If all three pass, a loan is created, due in **14 days**, and the book's available copies drop
   by 1. The catalog shows "You have N of 3 books borrowed", in green below the limit and red at it.
5. **Return.** From My Loans the student selects a loan and confirms Yes/No. The loan gets a return
   date and the available copies go back up by 1. The librarian can also return a book at the desk.
6. **Reserve.** A student can reserve a book only when no copy is free for them, they don't already
   have it on loan, and they haven't already reserved it. The reservation starts as **WAITING**.
7. **READY.** When a copy of that book comes back, the oldest WAITING reservation becomes
   **READY**. That copy is now **held** for that student. The catalog stops counting it as
   available, and anyone else who tries to borrow it is refused with "the returned copy is held for
   a student who reserved it".
8. **Borrow the held copy.** The reserving student borrows it as normal, and the reservation becomes
   **COMPLETED**. A student can also cancel a WAITING or READY reservation (**CANCELLED**), and that
   frees the held copy.

### The librarian's rules

- **Add / update a book:** title and author are required, and copies must be a whole number from
  0 to 99. On update, total copies can't go below the number of copies students have borrowed now.
- **Delete a book:** asks Yes/No first, and is refused while any copy is on loan.
- **Circulation desk:** lend or return by student ID. The ID must be 9 digits and belong to a
  registered student. Lending follows exactly the same rules as a student borrowing.
- **Active Loans:** every unreturned loan, marked On time or Overdue, filterable by student ID.
- **Reservations:** every reservation, filterable by status.

### Errors

Every problem shows a `JOptionPane` popup. A **warning** (yellow) means the user typed something
fixable. An **error** (red) means the action is blocked: borrowing limit, no free copy, wrong login,
database down. Database errors never show SQL or file paths.

---

## 2. How it works underneath

### Three layers

```
Swing panels (what you see, button clicks, popups)
    -> services (rules + SQL):  AuthService, LibraryService, Validator
        -> SQLite database file library.db, through JDBC (Database)
```

Panels never write SQL. Services never show windows. A service that refuses something throws a
`LibraryException`, and the panel catches it and shows it in a popup.

### What each file is for

| File | Job |
|---|---|
| `Main` | Starts the app: Nimbus look, `Database.initialize()`, opens `MainFrame`. If the DB can't open, shows an error and exits. |
| `MainFrame` | The one window. A `CardLayout` switches between login, sign-up and home. `showHome(user)` builds a `StudentPanel` or `LibrarianPanel`. |
| `LoginPanel` | Email + password fields, Log In and "Create a student account" buttons. |
| `SignUpPanel` | The five sign-up fields, Create Account and Back to Login. |
| `StudentPanel` | Tabs: Book Catalog (search, filter, borrow, reserve), My Loans (active / full history, return), My Reservations (`JList`, cancel). |
| `LibrarianPanel` | Tabs: Manage Books (form + table), Circulation (lend/return by student ID), Active Loans, Reservations. |
| `AuthService` | `login()` and `register()`. |
| `LibraryService` | Every library rule and query: search, add/update/delete, borrow, return, reserve, cancel, lists. |
| `Validator` | Input checks: email regex, student ID, full name, password policy, copies, required text. |
| `LibraryException` | Our exception. It carries a safe message plus "warning" or "error", which picks the popup icon and title. |
| `Database` | JDBC connection, creates the tables, sample data, password hashing, safe DB error message. |
| `User`, `Book` | Plain data classes. `Book.CATEGORIES` is the category list. |
| `schema.sql` | Readable copy of the tables and sample data, for reference only. The app doesn't load it. |
| `lib/sqlite-jdbc.jar` | The SQLite JDBC driver, the only outside library. |

### The tables

| Table | Holds | Links |
|---|---|---|
| `students` | ID (9 digits, PK), name, email (unique), password hash, salt, created date | - |
| `librarians` | ID, name, email (unique), password hash, salt | - |
| `books` | title, author, category, `total_copies`, `available_copies` | - |
| `loans` | student, book, borrowed on, due on, `returned_on` (NULL = still borrowed) | `student_id` → students, `book_id` → books |
| `reservations` | student, book, reserved on, `status` (WAITING / READY / COMPLETED / CANCELLED) | `student_id` → students, `book_id` → books |

CHECK constraints guard the data inside the database itself: the ID is 9 characters,
`0 <= available_copies <= total_copies`, and the status is one of the four values. Foreign keys are
switched on for every connection (`PRAGMA foreign_keys = ON`).

`available_copies` is the number of copies on the shelf. The "Available" column the student sees
also subtracts copies held for READY reservations (done in `searchBooks`).

### One action, start to finish: clicking Borrow

1. `StudentPanel.borrowSelected()` reads the selected row's book ID. If no row is selected, it shows
   a warning and stops.
2. It calls `LibraryService.borrowBook(studentId, bookId)`.
3. `borrowBook` opens a connection and checks `hasActiveLoan` (duplicate), then
   `activeLoansForStudent` (limit 3), then `getAvailableCopies` (copies on the shelf minus copies
   held for others). A failed check throws `LibraryException`.
4. **Transaction:** `setAutoCommit(false)`. It INSERTs into `loans`, then runs
   `UPDATE books SET available_copies = available_copies - 1`, then marks the student's own
   reservation for this book COMPLETED. Then `commit()`. On any SQL error it calls `rollback()`, so
   nothing half-saves.
5. Back in the panel there are two outcomes. On success it shows a "You borrowed …" popup and
   reloads the catalog. On a `LibraryException` it shows `JOptionPane` with the exception's message
   and icon.

Return works the same way, through `returnBook`: in one transaction it sets `returned_on`, adds 1
to available copies, and turns the oldest WAITING reservation READY.

---

## 3. Requirement → where it lives

From `Project - Group Project Description (20 Marks).pdf`.

### General requirements

| Requirement | Where |
|---|---|
| Buttons that navigate | `LoginPanel.signUpButton` → `MainFrame.showSignUp()`; `SignUpPanel.backButton` → `showLogin()`; Log Out → `MainFrame.logout()`; login → `showHome()` (`CardLayout`) |
| Text fields | `LoginPanel` / `SignUpPanel` fields, `StudentPanel.searchField`, `LibrarianPanel` book form, `studentIdField`, `loanFilterField` |
| Labels for instructions / feedback | password policy hint (`SignUpPanel`), `StudentPanel.loanCountLabel` (green/red), loan-days and reservation-status hints, `LibrarianPanel.circulationStatus` |
| Combo boxes and list | `categoryBox` (both panels), `loanViewBox`, `bookBox`, `statusBox`; `JList` = `StudentPanel.reservationsList` |
| Event handling | `ActionListener` (lambdas) on every button, combo box and Enter in fields; `ListSelectionListener` on the librarian's books table (fills the form); `ChangeListener` on both `JTabbedPane`s (reloads the opened tab) |
| Email validation (regex) | `Validator.email()` |
| Password policy | `Validator.newPassword()` (8+ chars, upper, lower, digit, symbol, confirm matches) |
| Database setup, user info stored | `Database.getConnection()` / `initialize()`; `AuthService.register()` writes `students` |
| Invalid credentials → error | `AuthService.login()` → "Invalid email or password." |
| Exception handling | `LibraryException`; `Database.databaseError()`; `NumberFormatException` in `Validator.copies()`; startup failure in `Main` |
| Report | `Report/CS342 Project Report.pdf`: overview (1), GUI elements (2), DB connection (3), exceptions (4), testing (5), API ethics (6) |

### Project 1 (Library Lending and Reservation)

| Requirement | Where |
|---|---|
| Roles: librarian / student | `User.isLibrarian()`; `MainFrame.showHome()`; librarian-only methods call `requireLibrarian()` |
| Add / update / delete books, record title, category, author, copies | `LibraryService.addBook/updateBook/deleteBook`; `LibrarianPanel` Manage Books tab |
| Search and filter by title or category | `LibraryService.searchBooks(text, category)`; catalog search bar |
| Borrow / return, borrowing history | `borrowBook`, `returnBook`, `getStudentLoans(id, activeOnly)`; My Loans "Full history" |
| Reserve when no copy is available | `reserveBook()` (refuses if a copy is free) |
| No borrowing without a free copy | `borrowBook` → `getAvailableCopies` |
| No duplicate active loan | `borrowBook` → `hasActiveLoan` |
| Max 3 active loans | `MAX_ACTIVE_LOANS = 3`, `activeLoansForStudent` |
| Copies go down / up on borrow / return | the `UPDATE books ... ± 1` inside both transactions |
| Tables students, books, loans, reservations | `Database.initialize()`, `schema.sql` (+ `librarians`) |
| Catalog with JTable, JTextField, JComboBox | `StudentPanel` Book Catalog tab |
| Borrow/return form with buttons and labels | `LibrarianPanel` Circulation tab |
| Loan history and reservation status screens | My Loans and My Reservations tabs; librarian Active Loans and Reservations tabs |
| CLO 3.2 API ethics (10 marks) | Report section 6; see the questions below |

---

## 4. Likely questions, short answers

**Why SQLite?** It is one file (`library.db`) with no server to install, so the project runs
anywhere straight from the ZIP. The JDBC driver is one jar. Moving to MySQL is mostly a change of
connection URL and driver. → `Database.URL`

**How do you connect to the database?** `DriverManager.getConnection("jdbc:sqlite:library.db")`,
then `PRAGMA foreign_keys = ON`. → `Database.getConnection()`

**How are passwords stored?** Never in plain text. We make a random 16-byte salt (`SecureRandom`),
hash `salt + ":" + password` with SHA-256 (`MessageDigest`), and store the hash and the salt.
Login re-hashes the typed password with the stored salt and compares. → `Database.hashPassword()`,
`AuthService.checkCredentials()`

**Why a salt?** Two users with the same password get different hashes, and precomputed hash tables
don't work.

**Why the same message for a wrong email and a wrong password?** So the login screen doesn't reveal
which emails are registered. → `AuthService.login()`

**What happens on invalid input?** `Validator` throws `LibraryException.warning(...)` before
anything touches the database, and the panel shows a yellow warning popup. Nothing is saved.
→ `Validator`, any panel's `catch (LibraryException ex)`

**What is `LibraryException` for?** It is one exception type for every expected problem. It carries
a user-safe message and whether it is a warning or an error, so every panel handles errors with
the same single `JOptionPane` line. → `LibraryException`

**What if the database fails?** The `SQLException` is caught and the details go to `System.err`
only. The user sees "The library database is not available right now…" with no SQL or file paths.
→ `Database.databaseError()`

**How do you prevent SQL injection?** Every query is a `PreparedStatement` with `?` placeholders,
so input is always data, never SQL. Typing `' OR 1=1 --` just searches for that text.

**What is a transaction, and where do you use one?** It groups several SQL statements so they all
save or none do: `setAutoCommit(false)`, then `commit()`, with `rollback()` on error. We use them
for borrow (loan + copies + reservation), return (loan + copies + next reservation) and delete
(reservations + loans + book). → `LibraryService`

**How is a reservation held?** On return, the oldest WAITING reservation becomes READY. Every
availability check subtracts READY reservations that belong to *other* students
(`readyReservationsForOthers`), so the copy looks unavailable to everyone except the student who
reserved it. When that student borrows it, the reservation becomes COMPLETED. If they cancel, it
becomes CANCELLED and the copy is free again. → `returnBook`, `getAvailableCopies`, `borrowBook`

**Can a student reserve a book that has a free copy?** No. They get a warning saying to borrow it
instead. They also can't reserve a book they already have, or reserve the same book twice.
→ `reserveBook()`

**How is "Overdue" decided?** The due date is compared with today's date, and an unreturned loan
past its due date shows Overdue. → `LibraryService.loanStatus()`

**Can a student become a librarian?** No. Sign-up only writes to `students`, and every librarian
method checks `requireLibrarian(user)` in the service, not only in the GUI.

**Why can't total copies go below the loaned count?** The books are physically out with students.
`available_copies` is recalculated as `total - onLoan`. → `updateBook()`

**Why is deleting a book refused while it's on loan?** That would lose track of copies students
still hold. Otherwise delete asks Yes/No and removes the book with its old loans and reservations
in one transaction. → `deleteBook()`

**How does navigation work?** One `JFrame` with a `CardLayout` holding named panels.
`cards.show(pages, "login")` switches screens. → `MainFrame`

**Which listeners do you use?** `ActionListener` for buttons, combo boxes and Enter;
`ListSelectionListener` for clicking a book row; `ChangeListener` to reload a tab when it opens.

**What privacy and ethics points apply?** We store only ID, name, email and password hash. Students
see only their own data, and the librarian sees ID and name, never emails or hashes. Errors don't
leak internals. The only outside library is open source (Apache 2.0). → Report section 6

**How did you test it?** Every case in the report's test table (T1–T26) was run, and each has a
screenshot in `Screenshots/`.

**What would you improve?** Due-date reminders and overdue fines, an expiry time for READY
reservations, password reset, and a shared MySQL server for several library desks.

---

## 5. Team split

Each member answers questions on their part, but everyone should know section 1.

**Member 1, عبدالإله عبدالعزيز منصور البراك (442106350): login, sign-up, validation, security.**
`LoginPanel`, `SignUpPanel`, `AuthService`, `Validator`, `LibraryException`.
Know: the sign-up rules, the email regex, the password policy, salted SHA-256 hashing, the
identical login error message, how `LibraryException` picks the popup, and API ethics.

**Member 2, ابراهيم سليمان ابراهيم السكيتي (452106906): database and library rules.**
`Database`, `LibraryService`, `Book`, `User`, `library.db`, `schema.sql`.
Know: the five tables and their keys, the JDBC connection, `PreparedStatement`, the three borrow
checks, transactions and rollback, and how READY holds a copy.

**Member 3, سامر عبدالعزيز الحربي (421108031): screens, navigation, testing.**
`Main`, `MainFrame`, `StudentPanel`, `LibrarianPanel`, `Screenshots/`.
Know: `CardLayout` navigation, each tab and its components, the three listener types, why panels
hold no SQL, and what each test case in the report checks.
