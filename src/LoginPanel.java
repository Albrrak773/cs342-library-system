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

public class LoginPanel extends JPanel {

    JTextField emailField = new JTextField(22);
    JPasswordField passwordField = new JPasswordField(22);
    JButton loginButton = new JButton("Log In");
    JButton signUpButton = new JButton("Create a student account");
    JLabel statusLabel = new JLabel(" ");

    private AuthService auth;
    private MainFrame frame;

    public LoginPanel(AuthService auth, MainFrame frame) {
        super(new GridBagLayout());
        this.auth = auth;
        this.frame = frame;

        JLabel title = new JLabel("University Library");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));

        JPanel fields = new JPanel(new GridLayout(2, 2, 8, 8));
        fields.add(new JLabel("Email:"));
        fields.add(emailField);
        fields.add(new JLabel("Password:"));
        fields.add(passwordField);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        buttons.add(loginButton);
        buttons.add(signUpButton);

        JLabel hint = new JLabel("Librarians use the account the library gave them.");
        hint.setForeground(new Color(90, 90, 90));

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.add(statusLabel, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        south.add(hint, BorderLayout.SOUTH);

        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Log in"),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        card.add(title, BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        add(card);

        loginButton.addActionListener(e -> logIn());
        passwordField.addActionListener(e -> logIn());
        signUpButton.addActionListener(e -> {
            clearFields();
            frame.showSignUp();
        });
    }

    private void logIn() {
        try {
            User user = auth.login(emailField.getText(), new String(passwordField.getPassword()));
            clearFields();
            frame.showHome(user);
        } catch (LibraryException ex) {
            passwordField.setText("");
            statusLabel.setText(ex.getMessage());
            statusLabel.setForeground(new Color(180, 30, 30));
            JOptionPane.showMessageDialog(this, ex.getMessage(), ex.getDialogTitle(), ex.getMessageType());
        }
    }

    private void clearFields() {
        emailField.setText("");
        passwordField.setText("");
        statusLabel.setText(" ");
    }
}
