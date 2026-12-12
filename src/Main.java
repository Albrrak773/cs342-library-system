import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception e) {
            // Keep default look and feel if Nimbus is not available
        }

        try {
            Database.initialize();
        } catch (SQLException e) {
            System.err.println("Database startup error: " + e.getMessage());
            JOptionPane.showMessageDialog(null,
                    "The library database is not available right now.\nThe program will close.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
