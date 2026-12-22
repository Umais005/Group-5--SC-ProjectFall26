package model;

import java.util.List;
import model.Groups.Area;
import model.Groups.Group;
import model.Support.Session;
import model.Users.User;

/** Sign up domain access: neighbourhood list and account creation through the facade. */
public class SignUpModel {
    public List<Area> areas() { return Session.facade.getAreas(); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getAreas()

    // DATABASE CONNECTION CODE: groups offered at sign up come from the groups table (active groups of the chosen neighborhood)
    // CALLED FROM: controller/SignUpController.java -> SignUpController.check()
    public List<Group> groupsIn(Area area) { return Session.facade.getActiveGroups(area); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getActiveGroups()
    // CALLED FROM: controller/SignUpController.java -> SignUpController.signUp()
    public boolean emailTaken(String email) { return !email.isEmpty() && Session.facade.emailTaken(email); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.emailTaken()
    // CALLED FROM: controller/SignUpController.java -> SignUpController.signUp()
    public boolean phoneTaken(String phone) { return !phone.isEmpty() && Session.facade.phoneTaken(phone); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.phoneTaken()

    // DATABASE CONNECTION CODE: INSERT INTO users (and the group join for the member roles)
    // CALLED FROM: controller/SignUpController.java -> SignUpController.signUp()
    public User register(String name, String email, String phone, Area area, String password, String role, Group group, String team) {
        return Session.facade.register(name, email, phone, area, password, role, group, team);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.register()
    }
}

