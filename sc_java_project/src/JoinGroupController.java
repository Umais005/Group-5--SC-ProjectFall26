import java.util.List;

/** Join Group: validation and orchestration. Updates Session.current after joining (the user object is replaced). */
class JoinGroupController {
    static final String ROLE_MEMBER = "Group Member", ROLE_TEAM = "Team Member";
    private final JoinGroupModel model = new JoinGroupModel();

    JoinGroupModel model() { return model; }

    boolean allowed() { return Access.plainUser(Session.current); }

    String blockedMessage() {
        return Access.inGroup(Session.current) ? "You already belong to a group." : "Only registered users without a group can join a group.";
    }

    List<Group> groups() { return model.groupsFor(Session.current); }

    String check(Group g, String role, String team, String email, String phone) {
        if (!allowed()) return blockedMessage();
        if (g == null) return "Next: select a group.";
        if (!g.isActive()) return "This group is not active.";
        if (role == null) return "Next: choose how you want to join.";
        if (!ROLE_MEMBER.equals(role) && !ROLE_TEAM.equals(role)) return "Invalid role.";
        if (ROLE_TEAM.equals(role) && team == null) return "Next: choose the team to apply to.";
        String e = Rules.clean(email), p = Rules.clean(phone);
        if (e.isEmpty() && p.isEmpty()) return "Enter an email or a phone number for confirmation.";
        return Rules.contactProblem(e, p);
    }

    Result join(Group g, String role, String team, String email, String phone) {
        String problem = check(g, role, team, email, phone);
        if (problem != null) return Result.fail(problem);
        try {
            JoinResult r = model.join(Session.current, g, role, ROLE_TEAM.equals(role) ? team : null, Rules.clean(email), Rules.clean(phone));
            Session.current = r.member;
            String msg = "You joined '" + g.groupName + "' as a " + (r.application == null ? "Group Member" : "Group Member (applied: " + r.application.teamName + ")")
                    + ".\nConfirmation sent via " + r.sentVia + ".";
            if (r.application != null) msg += "\nInterview date: " + r.application.interviewDate;
            return Result.ok(msg);
        } catch (RuntimeException ex) {
            return Result.fail("Could not join the group: " + ex.getMessage());
        }
    }
}
