public class User {

    private String id;
    private String name;
    private String role; // "STUDENT" or "LIBRARIAN"

    public User(String id, String name, String role) {
        this.id = id;
        this.name = name;
        this.role = role;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getRole() {
        return role;
    }

    public boolean isLibrarian() {
        return "LIBRARIAN".equals(role);
    }
}
