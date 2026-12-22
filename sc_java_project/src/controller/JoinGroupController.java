package controller;

import java.util.List;
import model.Groups.Group;
import model.Users.GroupMember;
import model.Groups.JoinResult;
import model.JoinGroupModel;
import model.Result;
import model.Rules;
import model.Support.Access;
import model.Support.Session;

/** Join Group: validation and orchestration. Updates Session.current after joining (the user object is replaced). */
public class JoinGroupController {
    public static final String ROLE_MEMBER = "Group Member", ROLE_TEAM = "Team Member";
    private final JoinGroupModel model = new JoinGroupModel();

    public JoinGroupModel model() { return model; }
    // CALLED FROM: view/JoinGroupView.java -> JoinGroupView constructor
    public boolean allowed() { return Access.canJoin(Session.current); }
    // CALLED FROM: view/JoinGroupView.java -> JoinGroupView constructor
    public String blockedMessage() {
        return "Only users without a group, Group Members and Team Members can join a group.";
    }
    // CALLED FROM: view/JoinGroupView.java -> JoinGroupView constructor
    public List<Group> groups() { return model.groupsFor(Session.current); }   // DEFINED IN: model/JoinGroupModel.java -> JoinGroupModel.groupsFor()
    // CALLED FROM: view/JoinGroupView.java -> JoinGroupView constructor
    public String check(Group g, String role, String team, String email, String phone) {
        if (!allowed()) return blockedMessage();
        if (g == null) return "Next: select a group.";
        if (!g.isActive()) return "This group is not active.";
        if (Access.joinedMember(Session.current) && (g.area == null || Session.current.area == null || !g.area.areaID.equals(Session.current.area.areaID)))
            return "You can only join groups of your own area.";
        if (role == null) return "Next: choose how you want to join.";
        if (!ROLE_MEMBER.equals(role) && !ROLE_TEAM.equals(role)) return "Invalid role.";
        if (ROLE_TEAM.equals(role) && team == null) return "Next: choose the team to apply to.";
        String e = Rules.clean(email), p = Rules.clean(phone);
        if (e.isEmpty() && p.isEmpty()) return "Enter an email or a phone number for confirmation.";
        return Rules.contactProblem(e, p);
    }
    // CALLED FROM: view/JoinGroupView.java -> JoinGroupView constructor
    public Result join(Group g, String role, String team, String email, String phone) {
        String problem = check(g, role, team, email, phone);
        if (problem != null) return Result.fail(problem);
        try {
            JoinResult r = model.join(Session.current, g, role, ROLE_TEAM.equals(role) ? team : null, Rules.clean(email), Rules.clean(phone));   // DEFINED IN: model/JoinGroupModel.java -> JoinGroupModel.join()
            Session.current = r.member;
            String msg = "You joined '" + g.groupName + "' as a " + (r.application == null ? "Group Member" : "Group Member (applied: " + r.application.teamName + ")")
                    + ".\nConfirmation sent via " + r.sentVia + ".";
            if (r.application != null) msg += "\nInterview date: " + r.application.interviewDate;
            return Result.ok(msg);
        } catch (RuntimeException ex) {
            return Result.fail("Could not join the group: " + ex.getMessage());
        }
    }

    /** My Groups: shows the joined groups and lets the member choose the active one (used by the other tabs). */
    public static class MyGroupsController {
        private final JoinGroupModel.MyGroupsModel model = new JoinGroupModel.MyGroupsModel();
        // CALLED FROM: view/MyGroupsView.java -> MyGroupsView constructor
        public boolean allowed() { return Access.joinedMember(Session.current); }
        // CALLED FROM: view/MyGroupsView.java -> MyGroupsView constructor
        public java.util.List<Group> joined() { return allowed() ? model.joined((GroupMember) Session.current) : new java.util.ArrayList<Group>(); }   // DEFINED IN: model/JoinGroupModel.java -> MyGroupsModel.joined()
        // CALLED FROM: view/MyGroupsView.java -> MyGroupsView constructor
        public Group active() { return allowed() ? ((GroupMember) Session.current).group : null; }
        // CALLED FROM: view/MyGroupsView.java -> MyGroupsView constructor
        public Result select(Group g) {
            if (!allowed() || g == null || !((GroupMember) Session.current).isInGroup(g)) return Result.fail("Select one of your groups.");
            model.select((GroupMember) Session.current, g);   // DEFINED IN: model/JoinGroupModel.java -> MyGroupsModel.select()
            return Result.ok("'" + g.groupName + "' is now your active group. The other tabs use it automatically.");
        }
    }
}
