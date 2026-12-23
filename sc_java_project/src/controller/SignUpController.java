package controller;

import javax.swing.JFrame;
import model.Groups.Area;
import model.Groups.Group;
import model.Result;
import model.Rules;
import model.SignUpModel;
import model.Support.Status;
import model.Users.User;

/** Sign up validation (barricade): existence, limit/range and combination tests, then the domain. */
public class SignUpController {
    private final SignUpModel model = new SignUpModel();
    // CALLED FROM: view/SignUpView.java -> SignUpView constructor
    public SignUpModel model() { return model; }

    /** Account types offered at sign up: label shown to the user, and the role stored in the database. */
    public static final String[] ROLE_LABELS = {
            "Resident (join a group later)",
            "Group Member (join a group now)",
            "Team Member (apply to a group's team now)",
            "Group Leader (request a new group later)",
            "Site Admin (manage groups, requests and events)"};
    public static final String[] ROLES = {Status.R_USER, Status.R_MEMBER, Status.R_TEAM, Status.R_LEADER, Status.R_ADMIN};

    /** A Site Admin does not belong to a neighborhood. */
    public static boolean needsArea(String role) { return !Status.R_ADMIN.equals(role); }

    public static boolean joinsGroup(String role) { return Status.R_MEMBER.equals(role) || Status.R_TEAM.equals(role); }

    /** Returns null when everything is valid, otherwise the next thing to fix. */
    // CALLED FROM: view/SignUpView.java -> SignUpView constructor
    public String check(String name, String email, String phone, Area area, String password, String confirm,
                 String role, Group group, String team) {
        String n = Rules.clean(name), e = Rules.clean(email), p = Rules.clean(phone);
        if (n.length() < 2) return "Next: enter your full name (2-50 letters).";
        if (!Rules.PERSON_FINAL.matcher(n).matches()) return "Name may contain letters, spaces, . ' and - only.";
        String contact = Rules.contactProblem(e, p);
        if (contact != null) return "Next: " + contact;
        if (role == null) return "Next: choose how you want to register.";
        if (area == null && needsArea(role)) return "Next: choose your neighborhood.";
        if (joinsGroup(role)) {
            if (model.groupsIn(area).isEmpty()) return "There is no active group in " + area.areaName + " yet - register as a Resident or Group Leader.";   // DEFINED IN: model/SignUpModel.java -> SignUpModel.groupsIn()
            if (group == null) return "Next: choose the group to join.";
            if (Status.R_TEAM.equals(role) && team == null) return "Next: choose the team to apply to.";
        }
        String pw = Rules.passwordProblem(password);
        if (pw != null) return "Next: " + pw + ".";
        if (!password.equals(confirm)) return "Next: the confirmation must match the password.";
        return null;
    }
    // CALLED FROM: view/SignUpView.java -> SignUpView constructor
    public Result signUp(String name, String email, String phone, Area area, String password, String confirm,
                  String role, Group group, String team) {
        String problem = check(name, email, phone, area, password, confirm, role, group, team);
        if (problem != null) return Result.fail(problem);
        String n = Rules.clean(name), e = Rules.clean(email), p = Rules.clean(phone);
        try {
            // DATABASE CONNECTION CODE: duplicate email / phone are looked up in the users table
            if (model.emailTaken(e)) return Result.fail("An account with this email already exists.");   // DEFINED IN: model/SignUpModel.java -> SignUpModel.emailTaken()
            if (model.phoneTaken(p)) return Result.fail("An account with this phone number already exists.");   // DEFINED IN: model/SignUpModel.java -> SignUpModel.phoneTaken()
            User u = model.register(n, e, p, needsArea(role) ? area : null, password, role, joinsGroup(role) ? group : null, Status.R_TEAM.equals(role) ? team : null);   // DEFINED IN: model/SignUpModel.java -> SignUpModel.register()
            return Result.ok("Account created for " + u.name + " (ID " + u.userID + ") as " + (u.role) + ". You can log in now.", u);
        } catch (RuntimeException ex) {
            return Result.fail("System error: " + ex.getMessage());
        }
    }
    // CALLED FROM: view/SignUpView.java -> SignUpView constructor
    public void openLogin(JFrame from) { Navigator.login(from); }   // DEFINED IN: controller/Navigator.java -> Navigator.login()
    // CALLED FROM: view/SignUpView.java -> SignUpView constructor
    public void back(JFrame from) { Navigator.welcome(from); }   // DEFINED IN: controller/Navigator.java -> Navigator.welcome()
}

