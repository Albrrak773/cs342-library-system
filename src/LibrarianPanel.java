import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

public class LibrarianPanel extends JPanel {

    private User user;
    private LibraryService library;

    // Manage Books tab
    JTextField titleField = new JTextField(22);
    JTextField authorField = new JTextField(22);
    JComboBox<String> categoryBox = new JComboBox<>(Book.CATEGORIES);
    JTextField copiesField = new JTextField(5);
    JButton addButton = new JButton("Add Book");
    JButton updateButton = new JButton("Update Book");
    JButton deleteButton = new JButton("Delete Book");
    JButton clearButton = new JButton("Clear Form");
    DefaultTableModel booksModel = createTableModel("Book ID", "Title", "Author", "Category", "Available", "Total");
    JTable booksTable = createTable(booksModel);

    // Circulation tab
    JTextField studentIdField = new JTextField(12);
    JComboBox<Book> bookBox = new JComboBox<>();
    JButton lendButton = new JButton("Lend Book");
    JButton returnBookButton = new JButton("Return Book");
    JLabel circulationStatus = new JLabel(" ");

    // Active Loans tab
    JTextField loanFilterField = new JTextField(12);
    JButton filterButton = new JButton("Filter");
    JButton showAllLoansButton = new JButton("Show All");
    DefaultTableModel loansModel = createTableModel("Loan ID", "Student ID", "Student", "Title", "Borrowed", "Due", "Status");
    JTable loansTable = createTable(loansModel);

    // Reservations tab
    JComboBox<String> statusBox = new JComboBox<>(new String[] {"All", "WAITING", "READY", "COMPLETED", "CANCELLED"});
    DefaultTableModel reservationsModel = createTableModel("Reservation ID", "Student ID", "Title", "Reserved On", "Status");
    JTable reservationsTable = createTable(reservationsModel);

    JTabbedPane tabs = new JTabbedPane();
    JButton logoutButton = new JButton("Log Out");

    public LibrarianPanel(User user, LibraryService library, MainFrame frame) {
        super(new BorderLayout(8, 8));
        this.user = user;
        this.library = library;
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        booksTable.getColumnModel().getColumn(0).setPreferredWidth(60);
        booksTable.getColumnModel().getColumn(1).setPreferredWidth(300);
        booksTable.getColumnModel().getColumn(2).setPreferredWidth(180);
        booksTable.getColumnModel().getColumn(3).setPreferredWidth(150);
        loansTable.getColumnModel().getColumn(3).setPreferredWidth(260);
        reservationsTable.getColumnModel().getColumn(2).setPreferredWidth(340);

        JLabel heading = new JLabel("Librarian: " + user.getName());
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 20f));

        JPanel header = new JPanel(new BorderLayout());
        header.add(heading, BorderLayout.WEST);
        header.add(logoutButton, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        tabs.addTab("Manage Books", buildBooksTab());
        tabs.addTab("Circulation", buildCirculationTab());
        tabs.addTab("Active Loans", buildLoansTab());
        tabs.addTab("Reservations", buildReservationsTab());
        add(tabs, BorderLayout.CENTER);

        logoutButton.addActionListener(e -> frame.logout());
        tabs.addChangeListener(e -> refreshCurrentTab());
        refreshCurrentTab();
    }

    private JPanel buildBooksTab() {
        JPanel form = new JPanel(new GridLayout(2, 4, 8, 8));
        form.add(new JLabel("Title:"));
        form.add(titleField);
        form.add(new JLabel("Author:"));
        form.add(authorField);
        form.add(new JLabel("Category:"));
        form.add(categoryBox);
        form.add(new JLabel("Total copies:"));
        form.add(copiesField);
        form.setBorder(BorderFactory.createTitledBorder("Book details (click a row to edit it)"));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);

        JPanel tab = new JPanel(new BorderLayout(6, 6));
        tab.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        tab.add(form, BorderLayout.NORTH);
        tab.add(new JScrollPane(booksTable), BorderLayout.CENTER);
        tab.add(buttons, BorderLayout.SOUTH);

        // Fill form fields when the user clicks a row
        booksTable.getSelectionModel().addListSelectionListener(e -> {
            int row = booksTable.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0) {
                titleField.setText((String) booksModel.getValueAt(row, 1));
                authorField.setText((String) booksModel.getValueAt(row, 2));
                categoryBox.setSelectedItem(booksModel.getValueAt(row, 3));
                copiesField.setText(String.valueOf(booksModel.getValueAt(row, 5)));
            }
        });

        addButton.addActionListener(e -> addBook());
        updateButton.addActionListener(e -> updateBook());
        deleteButton.addActionListener(e -> deleteBook());
        clearButton.addActionListener(e -> clearForm());
        return tab;
    }

    private JPanel buildCirculationTab() {
        JPanel form = new JPanel(new GridLayout(2, 2, 8, 8));
        form.add(new JLabel("Student ID (9 digits):"));
        form.add(studentIdField);
        form.add(new JLabel("Book:"));
        form.add(bookBox);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(lendButton);
        buttons.add(returnBookButton);

        JPanel box = new JPanel(new BorderLayout(8, 12));
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Lend or return a book at the desk"),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        box.add(form, BorderLayout.NORTH);
        box.add(buttons, BorderLayout.CENTER);
        box.add(circulationStatus, BorderLayout.SOUTH);

        JPanel tab = new JPanel(new BorderLayout());
        tab.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        tab.add(box, BorderLayout.NORTH);

        lendButton.addActionListener(e -> lendBook());
        returnBookButton.addActionListener(e -> returnBook());
        return tab;
    }

    private JPanel buildLoansTab() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        top.add(new JLabel("Student ID:"));
        top.add(loanFilterField);
        top.add(filterButton);
        top.add(showAllLoansButton);

        JPanel tab = new JPanel(new BorderLayout(6, 6));
        tab.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        tab.add(top, BorderLayout.NORTH);
        tab.add(new JScrollPane(loansTable), BorderLayout.CENTER);

        filterButton.addActionListener(e -> loadLoans());
        loanFilterField.addActionListener(e -> loadLoans());
        showAllLoansButton.addActionListener(e -> {
            loanFilterField.setText("");
            loadLoans();
        });
        return tab;
    }

    private JPanel buildReservationsTab() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        top.add(new JLabel("Status:"));
        top.add(statusBox);

        JPanel tab = new JPanel(new BorderLayout(6, 6));
        tab.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        tab.add(top, BorderLayout.NORTH);
        tab.add(new JScrollPane(reservationsTable), BorderLayout.CENTER);

        statusBox.addActionListener(e -> loadReservations());
        return tab;
    }

    private void addBook() {
        try {
            library.addBook(user, titleField.getText(), authorField.getText(),
                    (String) categoryBox.getSelectedItem(), copiesField.getText());
            JOptionPane.showMessageDialog(this, "The book was added.", "Done", JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            loadBooks();
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    private void updateBook() {
        int bookId = getSelectedBookId();
        if (bookId < 0) return;
        try {
            library.updateBook(user, bookId, titleField.getText(), authorField.getText(),
                    (String) categoryBox.getSelectedItem(), copiesField.getText());
            JOptionPane.showMessageDialog(this, "The book was updated.", "Done", JOptionPane.INFORMATION_MESSAGE);
            loadBooks();
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    private void deleteBook() {
        int bookId = getSelectedBookId();
        if (bookId < 0) return;
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete this book and its loan history? This cannot be undone.",
                "Please Confirm", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;
        try {
            library.deleteBook(user, bookId);
            JOptionPane.showMessageDialog(this, "The book was deleted.", "Done", JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            loadBooks();
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    private int getSelectedBookId() {
        int row = booksTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a book in the table first.",
                    "Warning", JOptionPane.WARNING_MESSAGE);
            return -1;
        }
        return (Integer) booksModel.getValueAt(row, 0);
    }

    private void clearForm() {
        titleField.setText("");
        authorField.setText("");
        copiesField.setText("");
        categoryBox.setSelectedIndex(0);
        booksTable.clearSelection();
    }

    private void lendBook() {
        Book book = (Book) bookBox.getSelectedItem();
        if (book == null) {
            JOptionPane.showMessageDialog(this, "Please select a book first.", "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            library.lendBook(user, studentIdField.getText(), book.getId());
            circulationStatus.setText("Lent \"" + book.getTitle() + "\" to student "
                    + studentIdField.getText().trim() + ". Due in " + LibraryService.LOAN_DAYS + " days.");
            circulationStatus.setForeground(new Color(0, 110, 50));
            loadBookChoices();
        } catch (LibraryException ex) {
            circulationStatus.setText(ex.getMessage());
            circulationStatus.setForeground(new Color(180, 30, 30));
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    private void returnBook() {
        Book book = (Book) bookBox.getSelectedItem();
        if (book == null) {
            JOptionPane.showMessageDialog(this, "Please select a book first.", "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            library.returnBookAtDesk(user, studentIdField.getText(), book.getId());
            circulationStatus.setText("\"" + book.getTitle() + "\" was returned by student "
                    + studentIdField.getText().trim() + ".");
            circulationStatus.setForeground(new Color(0, 110, 50));
            loadBookChoices();
        } catch (LibraryException ex) {
            circulationStatus.setText(ex.getMessage());
            circulationStatus.setForeground(new Color(180, 30, 30));
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    private void refreshCurrentTab() {
        int index = tabs.getSelectedIndex();
        if (index == 1) {
            loadBookChoices();
        } else if (index == 2) {
            loadLoans();
        } else if (index == 3) {
            loadReservations();
        } else {
            loadBooks();
        }
    }

    void loadBooks() {
        try {
            booksModel.setRowCount(0);
            for (Book b : library.searchBooks("", "All")) {
                booksModel.addRow(new Object[] {
                    b.getId(), b.getTitle(), b.getAuthor(), b.getCategory(),
                    b.getAvailableCopies(), b.getTotalCopies()
                });
            }
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    void loadBookChoices() {
        try {
            Book selected = (Book) bookBox.getSelectedItem();
            bookBox.removeAllItems();
            for (Book b : library.searchBooks("", "All")) {
                bookBox.addItem(b);
                if (selected != null && selected.getId() == b.getId()) {
                    bookBox.setSelectedItem(b);
                }
            }
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    void loadLoans() {
        try {
            loansModel.setRowCount(0);
            for (Object[] row : library.getActiveLoans(user, loanFilterField.getText())) {
                loansModel.addRow(row);
            }
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    void loadReservations() {
        try {
            reservationsModel.setRowCount(0);
            String status = (String) statusBox.getSelectedItem();
            for (Object[] row : library.getAllReservations(user, status)) {
                reservationsModel.addRow(row);
            }
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    private DefaultTableModel createTableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable createTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }
}
