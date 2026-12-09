import java.util.List;

/** Sign up domain access: neighbourhood list and account creation through the facade. */
class SignUpModel {
    List<Area> areas() { return Session.facade.getAreas(); }

    // DATABASE CONNECTION CODE: groups offered at sign up come from the groups table (active groups of the chosen neighborhood)
    List<Group> groupsIn(Area area) { return Session.facade.getActiveGroups(area); }

    boolean emailTaken(String email) { return !email.isEmpty() && Session.facade.emailTaken(email); }

    boolean phoneTaken(String phone) { return !phone.isEmpty() && Session.facade.phoneTaken(phone); }

    // DATABASE CONNECTION CODE: INSERT INTO users (and the group join for the member roles)
    User register(String name, String email, String phone, Area area, String password, String role, Group group, String team) {
        return Session.facade.register(name, email, phone, area, password, role, group, team);
    }
}
