import java.time.LocalDate;
import java.time.LocalTime;

/** Create a Schedule for event: validation (existence, range, overlap) before the domain is called. */
class CreateScheduleController {
    private final CreateScheduleModel model = new CreateScheduleModel();

    CreateScheduleModel model() { return model; }

    boolean allowed() { return Access.activeLeader(Session.current); }

    String blockedMessage() { return "Only a Group Leader with an active group can create schedules."; }

    String check(Event event, LocalDate date, Integer hour, Integer minute, String activity, String desc) {
        if (!allowed()) return blockedMessage();
        if (event == null) return "Next: select the event framework.";
        if (event.hasEnded()) return "This event has ended - no schedule can be added.";
        if (date == null || date.isBefore(LocalDate.now())) return "The date must not be in the past.";
        if (date.isAfter(event.eventDate)) return "The date cannot be after the event date (" + event.eventDate + ").";
        if (hour == null || minute == null) return "Next: choose the start time.";
        if (Rules.clean(activity).length() < 3) return "Next: enter the activity (3-50 characters).";
        if (Rules.cleanText(desc).length() < 5) return "Next: enter a description (5-200 characters).";
        Schedule clash = model.conflict(event, date, LocalTime.of(hour, minute));
        if (clash != null) return "That time overlaps with '" + clash.activity + "' at " + clash.scheduleTime
                + ". Entries must be " + Schedule.SLOT_MINUTES + " minutes apart.";
        return null;
    }

    Result create(Event event, LocalDate date, Integer hour, Integer minute, String activity, String desc) {
        String problem = check(event, date, hour, minute, activity, desc);
        if (problem != null) return Result.fail(problem);
        try {
            int observers = event.observerCount();
            Schedule s = model.create((GroupLeader) Session.current, event, date, LocalTime.of(hour, minute),
                    Rules.clean(activity), Rules.cleanText(desc));
            return Result.ok("Schedule saved: " + s.activity + " on " + s.scheduleDate + " at " + s.scheduleTime
                    + ".\nAlert sent to " + observers + " group members.", s);
        } catch (RuntimeException ex) {
            return Result.fail("System error: " + ex.getMessage());
        }
    }
}
