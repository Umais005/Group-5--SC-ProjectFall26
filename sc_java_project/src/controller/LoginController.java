package controller;

import javax.swing.JFrame;
import model.LoginModel;
import model.Result;
import model.Rules;
import model.Users.User;

/** Login validation (barricade): existence and format tests before the credentials reach the domain. */
public class LoginController {
    private final LoginModel model = new LoginModel();

    /** Returns null when the inputs may be submitted, otherwise the next thing to fix. */
    // CALLED FROM: view/LoginView.java -> LoginView constructor
    public String check(String identifier, String password) {
        String id = Rules.clean(identifier);
        if (id.isEmpty()) return "Next: enter your email address or phone number.";
        boolean phone = id.startsWith("+");
        if (phone && !Rules.PHONE_FINAL.matcher(id).matches()) return "Next: phone must be +92 followed by 10 digits.";
        if (!phone && !Rules.EMAIL_FINAL.matcher(id).matches()) return "Next: complete the email address (name@domain.com).";
        if (password == null || password.isEmpty()) return "Next: enter your password.";
        return null;
    }
    // CALLED FROM: view/LoginView.java -> LoginView constructor
    public Result login(JFrame from, String identifier, String password) {
        String problem = check(identifier, password);
        if (problem != null) return Result.fail("Missing or invalid input. " + problem);
        try {
            User user = model.authenticate(Rules.clean(identifier), password);   // DEFINED IN: model/LoginModel.java -> LoginModel.authenticate()
            if (user == null) return Result.fail("User email or password is incorrect.");
            model.startSession(user);   // DEFINED IN: model/LoginModel.java -> LoginModel.startSession()
            return Result.ok("Login successful. Welcome, " + user.name + "!", user);
        } catch (RuntimeException ex) {
            return Result.fail("The system is unavailable right now: " + ex.getMessage());
        }
    }
    // CALLED FROM: view/LoginView.java -> LoginView constructor
    public void openDashboard(JFrame from) { Navigator.dashboard(from); }   // DEFINED IN: controller/Navigator.java -> Navigator.dashboard()
    // CALLED FROM: view/LoginView.java -> LoginView constructor
    public void openSignUp(JFrame from) { Navigator.signUp(from); }   // DEFINED IN: controller/Navigator.java -> Navigator.signUp()
    // CALLED FROM: view/LoginView.java -> LoginView constructor
    public void back(JFrame from) { Navigator.welcome(from); }   // DEFINED IN: controller/Navigator.java -> Navigator.welcome()
    // CALLED FROM: view/LoginView.java -> LoginView constructor
    public String help() { return model.demoAccounts(); }   // DEFINED IN: model/LoginModel.java -> LoginModel.demoAccounts()
}

