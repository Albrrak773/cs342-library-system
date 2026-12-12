import javax.swing.JOptionPane;

// Custom exception carrying a safe message and a JOptionPane icon type (warning or error).
public class LibraryException extends Exception {

    private int messageType;

    public LibraryException(String message, int messageType) {
        super(message);
        this.messageType = messageType;
    }

    public static LibraryException warning(String message) {
        return new LibraryException(message, JOptionPane.WARNING_MESSAGE);
    }

    public static LibraryException error(String message) {
        return new LibraryException(message, JOptionPane.ERROR_MESSAGE);
    }

    public int getMessageType() {
        return messageType;
    }

    public String getDialogTitle() {
        return messageType == JOptionPane.WARNING_MESSAGE ? "Warning" : "Error";
    }
}
