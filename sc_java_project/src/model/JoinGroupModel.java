package model;

import java.util.List;
import model.Groups.Group;
import model.Groups.JoinResult;
import model.Support.Session;
import model.Users.User;

/** Join Group: domain access. */
public class JoinGroupModel {
    // CALLED FROM: controller/JoinGroupController.java -> JoinGroupController.groups()
    public List<Group> groupsFor(User u) { return Session.facade.getActiveGroups(u.area); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getActiveGroups()
    // CALLED FROM: controller/JoinGroupController.java -> JoinGroupController.join()
    public JoinResult join(User u, Group g, String role, String team, String email, String phone) {
        return Session.facade.joinGroup(u, g, role, team, email, phone);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.joinGroup()
    }
}

