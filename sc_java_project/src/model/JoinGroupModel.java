package model;

import model.Users.GroupMember;
import model.Groups.Group;

import java.util.List;
import model.Groups.Group;
import model.Groups.JoinResult;
import model.Support.Session;
import model.Users.User;

/** Join Group: domain access. */
public class JoinGroupModel {
    // CALLED FROM: controller/JoinGroupController.java -> JoinGroupController.groups()
    public List<Group> groupsFor(User u) {
        List<Group> list = new java.util.ArrayList<>(Session.facade.getActiveGroups(u.area));
        if (u instanceof GroupMember) list.removeIf(((GroupMember) u)::isInGroup);   // groups already joined are not offered again
        return list;
    }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getActiveGroups()
    // CALLED FROM: controller/JoinGroupController.java -> JoinGroupController.join()
    public JoinResult join(User u, Group g, String role, String team, String email, String phone) {
        return Session.facade.joinGroup(u, g, role, team, email, phone);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.joinGroup()
    }

    /** My Groups: the groups the member has joined and the choice of the active one. */
    public static class MyGroupsModel {
        public java.util.List<Group> joined(GroupMember m) { return new java.util.ArrayList<>(m.groups); }
        // CALLED FROM: controller/JoinGroupController.java -> MyGroupsController.select()
        public void select(GroupMember m, Group g) { Session.facade.selectGroup(m, g); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.selectGroup()
    }
}
