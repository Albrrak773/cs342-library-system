import java.util.regex.Pattern;

// Input validation methods shared by the forms and services.
public class Validator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern STUDENT_ID_PATTERN = Pattern.compile("^\\d{9}$");

    public static String requireText(String value, String fieldName, int maxLength) throws LibraryException {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            throw LibraryException.warning(fieldName + " is required.");
        }
        if (text.length() > maxLength) {
            throw LibraryException.warning(fieldName + " must be at most " + maxLength + " characters.");
        }
        return text;
    }

    public static String email(String value) throws LibraryException {
        String email = requireText(value, "Email", 100).toLowerCase();
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw LibraryException.warning("Please enter a valid email address, for example 441100001@qu.edu.sa.");
        }
        return email;
    }

    public static String studentId(String value) throws LibraryException {
        String id = requireText(value, "Student ID", 9);
        if (!STUDENT_ID_PATTERN.matcher(id).matches()) {
            throw LibraryException.warning("Student ID must be exactly 9 digits.");
        }
        return id;
    }

    public static String fullName(String value) throws LibraryException {
        String name = requireText(value, "Full name", 60);
        if (name.length() < 3) {
            throw LibraryException.warning("Full name must be 3 to 60 letters (spaces allowed, no digits).");
        }
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (!Character.isLetter(c) && c != ' ' && c != '.' && c != '\'' && c != '-') {
                throw LibraryException.warning("Full name must be 3 to 60 letters (spaces allowed, no digits).");
            }
        }
        return name;
    }

    public static void newPassword(String password, String confirm) throws LibraryException {
        if (password.length() < 8) {
            throw LibraryException.warning("Password must be at least 8 characters long.");
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSymbol = false;

        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
            else if (!Character.isWhitespace(c)) hasSymbol = true;
        }

        if (!hasUpper || !hasLower || !hasDigit || !hasSymbol) {
            throw LibraryException.warning(
                    "Password must contain an uppercase letter, a lowercase letter, a digit and a symbol (for example @ or #).");
        }
        if (!password.equals(confirm)) {
            throw LibraryException.warning("The two passwords do not match.");
        }
    }

    public static int copies(String value) throws LibraryException {
        String text = requireText(value, "Total copies", 10);
        try {
            int n = Integer.parseInt(text);
            if (n < 0 || n > 99) {
                throw LibraryException.warning("Total copies must be between 0 and 99.");
            }
            return n;
        } catch (NumberFormatException e) {
            throw LibraryException.warning("Total copies must be a whole number, for example 3.");
        }
    }
}
