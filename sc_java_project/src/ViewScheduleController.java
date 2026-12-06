import java.util.List;

/** View event schedule: pre-condition checks (event ended, schedule deleted/not created, actor in group). */
class ViewScheduleController {
    private final ViewScheduleModel model = new ViewScheduleModel();

    ViewScheduleModel model() { return model; }

    boolean allowed() { return Access.inGroup(Session.current); }

    String blockedMessage() { return "Only members of a group can view event schedules."; }

    Result view(Group g, Event e) {
        if (!allowed()) return Result.fail(blockedMessage());
        if (g == null) return Result.fail("Open a group first.");
        if (e == null) return Result.fail("Select an event first.");
        GroupMember viewer = (GroupMember) Session.current;
        if (!viewer.isInGroup(e.group) || !viewer.isInGroup(g)) return Result.fail("You can only view schedules of your own group.");
        if (e.hasEnded()) return Result.fail("Exception: the event '" + e.eventName + "' has ended.");
        try {
            List<Schedule> list = model.schedule(viewer, e);
            if (list.isEmpty()) {
                if (e.hasDeletedSchedules()) return Result.fail("Exception: the schedule of '" + e.eventName + "' has been deleted.");
                return Result.fail("No schedule has been created for '" + e.eventName + "' yet.");
            }
            return Result.ok("Schedule of '" + e.eventName + "' displayed (" + list.size() + " entries).", list);
        } catch (RuntimeException ex) {
            return Result.fail("System error: " + ex.getMessage());
        }
    }
}
