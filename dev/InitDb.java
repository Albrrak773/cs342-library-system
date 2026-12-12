/** Developer tool: creates a fresh library.db with the sample data in the current folder. */
public class InitDb {
    public static void main(String[] args) throws Exception {
        Database.initialize();
    }
}
