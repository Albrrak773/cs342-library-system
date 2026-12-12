import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

public class StudentPanel extends JPanel {

    private User user;
    private LibraryService library;

    // Book Catalog tab
    JTextField searchField = new JTextField(20);
    JComboBox<String> categoryBox = new JComboBox<>();
    JButton searchButton = new JButton("Search");
    JButton showAllButton = new JButton("Show All");
    DefaultTableModel catalogModel = createTableModel("Book ID", "Title", "Author", "Category", "Available", "Total");
    JTable catalogTable = createTable(catalogModel);
    JButton borrowButton = new JButton("Borrow Selected Book");
    JButton reserveButton = new JButton("Reserve Selected Book");
    JLabel loanCountLabel = new JLabel(" ");

    // My Loans tab
    JComboBox<String> loanViewBox = new JComboBox<>(new String[] {"Active loans", "Full history"});
    DefaultTableModel loansModel = createTableModel("Loan ID", "Book ID", "Title", "Borrowed", "Due", "Status");
    JTable loansTable = createTable(loansModel);
    JButton returnButton = new JButton("Return Selected Book");

    // My Reservations tab
    DefaultListModel<String> reservationsModel = new DefaultListModel<>();
    JList<String> reservationsList = new JList<>(reservationsModel);
    private List<Integer> reservationIds = new ArrayList<>();
    JButton cancelReservationButton = new JButton("Cancel Selected Reservation");

    JTabbedPane tabs = new JTabbedPane();
    JButton logoutButton = new JButton("Log Out");

    public StudentPanel(User user, LibraryService library, MainFrame frame) {
        super(new BorderLayout(8, 8));
        this.user = user;
        this.library = library;
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        categoryBox.addItem("All");
        for (String c : Book.CATEGORIES) {
            categoryBox.addItem(c);
        }

        catalogTable.getColumnModel().getColumn(0).setPreferredWidth(60);
        catalogTable.getColumnModel().getColumn(1).setPreferredWidth(300);
        catalogTable.getColumnModel().getColumn(2).setPreferredWidth(180);
        catalogTable.getColumnModel().getColumn(3).setPreferredWidth(150);
        loansTable.getColumnModel().getColumn(0).setPreferredWidth(60);
        loansTable.getColumnModel().getColumn(1).setPreferredWidth(60);
        loansTable.getColumnModel().getColumn(2).setPreferredWidth(300);

        JLabel welcome = new JLabel("Welcome, " + user.getName() + "  (" + user.getId() + ")");
        welcome.setFont(welcome.getFont().deriveFont(Font.BOLD, 20f));

        JPanel header = new JPanel(new BorderLayout());
        header.add(welcome, BorderLayout.WEST);
        header.add(logoutButton, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        tabs.addTab("Book Catalog", buildCatalogTab());
        tabs.addTab("My Loans", buildLoansTab());
        tabs.addTab("My Reservations", buildReservationsTab());
        add(tabs, BorderLayout.CENTER);

        logoutButton.addActionListener(e -> frame.logout());
        tabs.addChangeListener(e -> refreshCurrentTab());
        refreshCurrentTab();
    }

    private JPanel buildCatalogTab() {
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        searchBar.add(new JLabel("Title or author:"));
        searchBar.add(searchField);
        searchBar.add(new JLabel("Category:"));
        searchBar.add(categoryBox);
        searchBar.add(searchButton);
        searchBar.add(showAllButton);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.add(borrowButton);
        actions.add(reserveButton);
        actions.add(loanCountLabel);

        JPanel tab = new JPanel(new BorderLayout(6, 6));
        tab.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        tab.add(searchBar, BorderLayout.NORTH);
        tab.add(new JScrollPane(catalogTable), BorderLayout.CENTER);
        tab.add(actions, BorderLayout.SOUTH);

        searchButton.addActionListener(e -> loadCatalog());
        searchField.addActionListener(e -> loadCatalog());
        categoryBox.addActionListener(e -> loadCatalog());
        showAllButton.addActionListener(e -> {
            searchField.setText("");
            categoryBox.setSelectedIndex(0);
            loadCatalog();
        });
        borrowButton.addActionListener(e -> borrowSelected());
        reserveButton.addActionListener(e -> reserveSelected());
        return tab;
    }

    private JPanel buildLoansTab() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        top.add(new JLabel("Show:"));
        top.add(loanViewBox);

        JLabel hint = new JLabel("Loans are for " + LibraryService.LOAN_DAYS + " days. Maximum "
                + LibraryService.MAX_ACTIVE_LOANS + " books at a time.");
        hint.setForeground(new Color(90, 90, 90));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.add(returnButton);
        actions.add(hint);

        JPanel tab = new JPanel(new BorderLayout(6, 6));
        tab.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        tab.add(top, BorderLayout.NORTH);
        tab.add(new JScrollPane(loansTable), BorderLayout.CENTER);
        tab.add(actions, BorderLayout.SOUTH);

        loanViewBox.addActionListener(e -> loadLoans());
        returnButton.addActionListener(e -> returnSelected());
        return tab;
    }

    private JPanel buildReservationsTab() {
        reservationsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        reservationsList.setFixedCellHeight(26);

        JLabel hint = new JLabel(
                "<html>WAITING: waiting for a copy.  READY: a copy was returned, go to the Book Catalog to borrow it."
                + "<br>COMPLETED: you borrowed it.  CANCELLED: you cancelled it.</html>");
        hint.setForeground(new Color(90, 90, 90));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.add(cancelReservationButton);

        JPanel tab = new JPanel(new BorderLayout(6, 6));
        tab.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        tab.add(hint, BorderLayout.NORTH);
        tab.add(new JScrollPane(reservationsList), BorderLayout.CENTER);
        tab.add(actions, BorderLayout.SOUTH);

        cancelReservationButton.addActionListener(e -> cancelSelected());
        return tab;
    }

    private void borrowSelected() {
        int row = catalogTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a book in the table first.",
                    "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int bookId = (Integer) catalogModel.getValueAt(row, 0);
        String title = (String) catalogModel.getValueAt(row, 1);
        try {
            library.borrowBook(user.getId(), bookId);
            JOptionPane.showMessageDialog(this, "You borrowed \"" + title + "\". Please return it within "
                    + LibraryService.LOAN_DAYS + " days.", "Done", JOptionPane.INFORMATION_MESSAGE);
            loadCatalog();
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    private void reserveSelected() {
        int row = catalogTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a book in the table first.",
                    "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int bookId = (Integer) catalogModel.getValueAt(row, 0);
        String title = (String) catalogModel.getValueAt(row, 1);
        try {
            library.reserveBook(user, bookId);
            JOptionPane.showMessageDialog(this,
                    "\"" + title + "\" is reserved. Check My Reservations for updates.",
                    "Done", JOptionPane.INFORMATION_MESSAGE);
            loadCatalog();
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    private void returnSelected() {
        int row = loansTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a loan in the table first.",
                    "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String status = (String) loansModel.getValueAt(row, 5);
        if (status.startsWith("Returned")) {
            JOptionPane.showMessageDialog(this, "This book has already been returned.",
                    "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int bookId = (Integer) loansModel.getValueAt(row, 1);
        String title = (String) loansModel.getValueAt(row, 2);
        int choice = JOptionPane.showConfirmDialog(this, "Return \"" + title + "\"?",
                "Please Confirm", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            library.returnBook(user.getId(), bookId);
            JOptionPane.showMessageDialog(this, "\"" + title + "\" has been returned. Thank you.",
                    "Done", JOptionPane.INFORMATION_MESSAGE);
            loadLoans();
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    private void cancelSelected() {
        int index = reservationsList.getSelectedIndex();
        if (index < 0) {
            JOptionPane.showMessageDialog(this, "Please select a reservation in the list first.",
                    "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this, "Cancel this reservation?",
                "Please Confirm", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            library.cancelReservation(user.getId(), reservationIds.get(index));
            JOptionPane.showMessageDialog(this, "The reservation has been cancelled.",
                    "Done", JOptionPane.INFORMATION_MESSAGE);
            loadReservations();
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    private void refreshCurrentTab() {
        int index = tabs.getSelectedIndex();
        if (index == 1) {
            loadLoans();
        } else if (index == 2) {
            loadReservations();
        } else {
            loadCatalog();
        }
    }

    void loadCatalog() {
        try {
            catalogModel.setRowCount(0);
            String category = (String) categoryBox.getSelectedItem();
            for (Book b : library.searchBooks(searchField.getText(), category)) {
                catalogModel.addRow(new Object[] {
                    b.getId(), b.getTitle(), b.getAuthor(), b.getCategory(),
                    b.getAvailableCopies(), b.getTotalCopies()
                });
            }
            int active = library.getActiveLoanCount(user.getId());
            loanCountLabel.setText("You have " + active + " of " + LibraryService.MAX_ACTIVE_LOANS + " books borrowed.");
            loanCountLabel.setForeground(active < LibraryService.MAX_ACTIVE_LOANS
                    ? new Color(0, 110, 50) : new Color(180, 30, 30));
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    void loadLoans() {
        try {
            loansModel.setRowCount(0);
            boolean activeOnly = (loanViewBox.getSelectedIndex() == 0);
            for (Object[] row : library.getStudentLoans(user.getId(), activeOnly)) {
                loansModel.addRow(row);
            }
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    void loadReservations() {
        try {
            reservationsModel.clear();
            reservationIds.clear();
            for (Object[] r : library.getStudentReservations(user.getId())) {
                reservationIds.add((Integer) r[0]);
                reservationsModel.addElement(String.format("%-10s  %s   (reserved %s)", r[3], r[1], r[2]));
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
