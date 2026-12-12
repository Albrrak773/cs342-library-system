import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

public class SignUpPanel extends JPanel {

    JTextField idField = new JTextField(22);
    JTextField nameField = new JTextField(22);
    JTextField emailField = new JTextField(22);
    JPasswordField passwordField = new JPasswordField(22);
    JPasswordField confirmField = new JPasswordField(22);
    JButton createButton = new JButton("Create Account");
    JButton backButton = new JButton("Back to Login");

    private AuthService auth;
    private MainFrame frame;

    public SignUpPanel(AuthService auth, MainFrame frame) {
        super(new GridBagLayout());
        this.auth = auth;
        this.frame = frame;

        JLabel title = new JLabel("Create a Student Account");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));

        JPanel fields = new JPanel(new GridLayout(5, 2, 8, 8));
        fields.add(new JLabel("Student ID (9 digits):"));
        fields.add(idField);
        fields.add(new JLabel("Full name:"));
        fields.add(nameField);
        fields.add(new JLabel("Email:"));
        fields.add(emailField);
        fields.add(new JLabel("Password:"));
        fields.add(passwordField);
        fields.add(new JLabel("Confirm password:"));
        fields.add(confirmField);

        JLabel hint = new JLabel(
                "Password: 8+ characters with an uppercase letter, a lowercase letter, a digit and a symbol.");
        hint.setForeground(new Color(90, 90, 90));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        buttons.add(createButton);
        buttons.add(backButton);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.add(hint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);

        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Sign up"),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        card.add(title, BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        add(card);

        createButton.addActionListener(e -> createAccount());
        backButton.addActionListener(e -> {
            clearFields();
            frame.showLogin();
        });
    }

    private void createAccount() {
        try {
            auth.register(
                    idField.getText(),
                    nameField.getText(),
                    emailField.getText(),
                    new String(passwordField.getPassword()),
                    new String(confirmField.getPassword()));
            JOptionPane.showMessageDialog(this, "Account created. You can log in now.",
                    "Done", JOptionPane.INFORMATION_MESSAGE);
            clearFields();
            frame.showLogin();
        } catch (LibraryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    private void clearFields() {
        idField.setText("");
        nameField.setText("");
        emailField.setText("");
        passwordField.setText("");
        confirmField.setText("");
    }
}
