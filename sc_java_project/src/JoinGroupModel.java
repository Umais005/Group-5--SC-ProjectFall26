import java.util.List;

/** Join Group: domain access. */
class JoinGroupModel {
    List<Group> groupsFor(User u) { return Session.facade.getActiveGroups(u.area); }

    JoinResult join(User u, Group g, String role, String team, String email, String phone) {
        return Session.facade.joinGroup(u, g, role, team, email, phone);
    }
}
