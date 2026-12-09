import java.util.List;

/** Request for Group Establishment: validation (name format, uniqueness, one pending request). */
class GroupRequestController {
    private final GroupRequestModel model = new GroupRequestModel();

    GroupRequestModel model() { return model; }

    boolean allowed() { return Access.leaderWithoutGroup(Session.current); }

    String blockedMessage() { return "Only a Group Leader who has no group yet can request a new group."; }

    GroupLeader me() { return (GroupLeader) Session.current; }

    boolean pending() { return allowed() && model.pending(me()); }

    List<Request> history() { return allowed() ? model.history(me()) : new java.util.ArrayList<>(); }

    String check(String name, Area area, String desc) {
        if (!allowed()) return blockedMessage();
        if (model.pending(me())) return "You already have a request waiting for review.";
        String n = Rules.clean(name), d = Rules.cleanText(desc);
        if (n.length() < 3) return "Next: enter the group name (3-50 characters).";
        if (!Rules.TITLE_FINAL.matcher(n).matches()) return "Group name may only have letters, digits, spaces and -.";
        if (area == null) return "Next: choose the neighborhood.";
        if (model.nameTaken(area, n)) return "A group with this name already exists in " + area.areaName + ".";
        if (d.length() < 10) return "Next: describe the group's purpose (10-300 characters).";
        return null;
    }

    Result submit(String name, Area area, String desc) {
        String problem = check(name, area, desc);
        if (problem != null) return Result.fail(problem);
        try {
            Request r = model.submit(me(), Rules.clean(name), area, Rules.cleanText(desc));
            return Result.ok("Request #" + r.requestID + " for '" + r.groupName + "' was submitted (status: " + r.requestStatus + "). A Site Admin will review it.", r);
        } catch (RuntimeException ex) {
            return Result.fail("Could not submit the request: " + ex.getMessage());
        }
    }
}
