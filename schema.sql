-- University Library Lending and Reservation System
-- Tables and sample data of library.db (SQLite).
-- The program creates the same tables itself in Database.initialize(); this file is for reference.

-- Students who signed up. The student ID is the 9-digit university number.
-- Passwords are stored as salted SHA-256 hashes, never as plain text.
CREATE TABLE students (
    student_id    TEXT PRIMARY KEY CHECK (length(student_id) = 9),
    full_name     TEXT NOT NULL,
    email         TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    salt          TEXT NOT NULL,
    created_on    TEXT NOT NULL DEFAULT (date('now'))
);

INSERT INTO students (student_id, full_name, email, password_hash, salt, created_on) VALUES
    ('441100001', 'Ahmed Alharbi', '441100001@qu.edu.sa', '86YkSKeimT+CmIMHy5vTS3uZZgUT1DzKGUyh48+d3lU=', '9e5sCvIy9lI1GcKqGAsJIw==', '2026-12-12'),
    ('441100002', 'Sara Alotaibi', '441100002@qu.edu.sa', 'VD+PdQfalfYA+YYzm+JCzhVmXA3rIcOjxF3H4BB2+8I=', '56TSfMkowkzCZ5Vld28LDQ==', '2026-12-12');

-- Library staff. Librarian accounts are added here, not through the sign-up screen.
CREATE TABLE librarians (
    librarian_id  INTEGER PRIMARY KEY AUTOINCREMENT,
    full_name     TEXT NOT NULL,
    email         TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    salt          TEXT NOT NULL
);

INSERT INTO librarians (librarian_id, full_name, email, password_hash, salt) VALUES
    (1, 'Library Admin', 'librarian@qu.edu.sa', 'WjAZRVpCh3XuCSkZCTnlNdkK6Y3TQ0EsbJyNBKwAcV4=', 'XL2QnecTLl6LNzyuu+6hLA==');

-- The catalog. available_copies drops when a copy is borrowed and can never go
-- below 0 or above total_copies.
CREATE TABLE books (
    book_id          INTEGER PRIMARY KEY AUTOINCREMENT,
    title            TEXT NOT NULL,
    author           TEXT NOT NULL,
    category         TEXT NOT NULL,
    total_copies     INTEGER NOT NULL CHECK (total_copies >= 0),
    available_copies INTEGER NOT NULL,
    CHECK (available_copies >= 0 AND available_copies <= total_copies)
);

INSERT INTO books (book_id, title, author, category, total_copies, available_copies) VALUES
    (1,  'Introduction to Algorithms',           'Thomas H. Cormen',     'Computer Science',     3, 2),
    (2,  'Java: How to Program',                 'Paul Deitel',          'Computer Science',     4, 3),
    (3,  'Database System Concepts',             'Abraham Silberschatz', 'Computer Science',     2, 2),
    (4,  'Clean Code',                           'Robert C. Martin',     'Computer Science',     1, 1),
    (5,  'Computer Graphics with OpenGL',        'Donald Hearn',         'Computer Science',     1, 0),
    (6,  'Numerical Methods for Engineers',      'Steven C. Chapra',     'Mathematics',          3, 3),
    (7,  'Operations Research: An Introduction', 'Hamdy A. Taha',        'Mathematics',          2, 2),
    (8,  'Calculus: Early Transcendentals',      'James Stewart',        'Mathematics',          5, 5),
    (9,  'Fundamentals of Physics',              'David Halliday',       'Physics',              2, 1),
    (10, 'Software Engineering',                 'Ian Sommerville',      'Software Engineering', 3, 3),
    (11, 'The Pragmatic Programmer',             'Andrew Hunt',          'Software Engineering', 1, 1),
    (12, 'Riyad as-Salihin',                     'Imam an-Nawawi',       'Islamic Studies',      4, 4),
    (13, 'English Grammar in Use',               'Raymond Murphy',       'Languages',            2, 2);

-- One row per borrowed copy. An active loan has returned_on = NULL.
CREATE TABLE loans (
    loan_id     INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id  TEXT NOT NULL REFERENCES students(student_id),
    book_id     INTEGER NOT NULL REFERENCES books(book_id),
    borrowed_on TEXT NOT NULL,
    due_on      TEXT NOT NULL,
    returned_on TEXT
);

INSERT INTO loans (loan_id, student_id, book_id, borrowed_on, due_on, returned_on) VALUES
    (1, '441100001', 1, '2026-12-01', '2026-12-15', NULL),
    (2, '441100001', 2, '2026-12-03', '2026-12-17', NULL),
    (3, '441100001', 6, '2026-11-10', '2026-11-24', '2026-11-20'),
    (4, '441100002', 5, '2026-11-20', '2026-12-04', NULL),
    (5, '441100002', 9, '2026-11-15', '2026-11-29', NULL);

-- Reservations for books with no free copy. WAITING becomes READY when a copy
-- comes back, then COMPLETED when the student borrows it. The student can
-- cancel a WAITING or READY reservation (CANCELLED).
-- The sample data has no reservations.
CREATE TABLE reservations (
    reservation_id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id     TEXT NOT NULL REFERENCES students(student_id),
    book_id        INTEGER NOT NULL REFERENCES books(book_id),
    reserved_on    TEXT NOT NULL,
    status         TEXT NOT NULL CHECK (status IN ('WAITING', 'READY', 'COMPLETED', 'CANCELLED'))
);
