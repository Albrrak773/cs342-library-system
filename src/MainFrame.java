import java.awt.CardLayout;
import javax.swing.JFrame;
import javax.swing.JPanel;

// Main window that switches between Login, Sign Up, Student, and Librarian pages.
public class MainFrame extends JFrame {

    private CardLayout cards = new CardLayout();
    private JPanel pages = new JPanel(cards);
    private AuthService auth = new AuthService();
    private LibraryService library = new LibraryService();
    private JPanel currentHome;

    public MainFrame() {
        super("University Library - Lending and Reservation System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        pages.add(new LoginPanel(auth, this), "login");
        pages.add(new SignUpPanel(auth, this), "signup");

        setContentPane(pages);
        setSize(980, 640);
        setLocationRelativeTo(null);
    }

    public void showLogin() {
        cards.show(pages, "login");
        setTitle("University Library - Lending and Reservation System");
    }

    public void showSignUp() {
        cards.show(pages, "signup");
        setTitle("University Library - Lending and Reservation System");
    }

    public void showHome(User user) {
        if (currentHome != null) {
            pages.remove(currentHome);
        }
        if (user.isLibrarian()) {
            currentHome = new LibrarianPanel(user, library, this);
            pages.add(currentHome, "home");
        } else {
            currentHome = new StudentPanel(user, library, this);
            pages.add(currentHome, "home");
        }
        cards.show(pages, "home");
        setTitle("University Library - " + user.getName());
    }

    public void logout() {
        if (currentHome != null) {
            pages.remove(currentHome);
            currentHome = null;
        }
        showLogin();
    }
}
