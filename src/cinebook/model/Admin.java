package cinebook.model;

public class Admin extends User {
    public static final String ROLE = "ADMIN";

    public Admin(String username, String password) {
        super(username, password, ROLE);
    }

    @Override
    public String getDashboardTitle() {
        return "CineBook - Admin Control Panel (" + username + ")";
    }
}
