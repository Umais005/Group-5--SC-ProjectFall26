import javax.swing.JFrame;

/** Login validation (barricade): existence and format tests before the credentials reach the domain. */
class LoginController {
    private final LoginModel model = new LoginModel();

    /** Returns null when the inputs may be submitted, otherwise the next thing to fix. */
    String check(String identifier, String password) {
        String id = Rules.clean(identifier);
        if (id.isEmpty()) return "Next: enter your email address or phone number.";
        boolean phone = id.startsWith("+");
        if (phone && !Rules.PHONE_FINAL.matcher(id).matches()) return "Next: phone must be +92 followed by 10 digits.";
        if (!phone && !Rules.EMAIL_FINAL.matcher(id).matches()) return "Next: complete the email address (name@domain.com).";
        if (password == null || password.isEmpty()) return "Next: enter your password.";
        return null;
    }

    Result login(JFrame from, String identifier, String password) {
        String problem = check(identifier, password);
        if (problem != null) return Result.fail("Missing or invalid input. " + problem);
        try {
            User user = model.authenticate(Rules.clean(identifier), password);
            if (user == null) return Result.fail("User email or password is incorrect.");
            model.startSession(user);
            return Result.ok("Login successful. Welcome, " + user.name + "!", user);
        } catch (RuntimeException ex) {
            return Result.fail("The system is unavailable right now: " + ex.getMessage());
        }
    }

    void openDashboard(JFrame from) { Navigator.dashboard(from); }
    void openSignUp(JFrame from) { Navigator.signUp(from); }
    void back(JFrame from) { Navigator.welcome(from); }
    String help() { return model.demoAccounts(); }
}
