package controller;

import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;
import model.EventScheduleModel.CreateScheduleModel;
import model.EventScheduleModel.ViewScheduleModel;
import model.Events.Event;
import model.Events.Schedule;
import model.Groups.Group;
import model.Result;
import model.Rules;
import model.Support.Access;
import model.Support.Session;
import model.Users.GroupLeader;
import model.Users.GroupMember;

/** EventScheduleController: the functions of one screen, one nested class each. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class EventScheduleController {
    /** View event schedule: pre-condition checks (event ended, schedule deleted/not created, actor in group). */
    public static class ViewScheduleController {
        private final ViewScheduleModel model = new ViewScheduleModel();
        // CALLED FROM: view/ViewScheduleView.java -> ViewScheduleView constructor
        public ViewScheduleModel model() { return model; }
        // CALLED FROM: view/ViewScheduleView.java -> ViewScheduleView constructor
        public boolean allowed() { return Access.inGroup(Session.current); }
        // CALLED FROM: view/ViewScheduleView.java -> ViewScheduleView constructor
        public String blockedMessage() { return "Only members of a group can view event schedules."; }
        // CALLED FROM: view/ViewScheduleView.java -> ViewScheduleView constructor
        public Result view(Group g, Event e) {
            if (!allowed()) return Result.fail(blockedMessage());
            if (g == null) return Result.fail("Open a group first.");
            if (e == null) return Result.fail("Select an event first.");
            GroupMember viewer = (GroupMember) Session.current;
            if (!viewer.isInGroup(e.group) || !viewer.isInGroup(g)) return Result.fail("You can only view schedules of your own group.");
            if (e.hasEnded()) return Result.fail("Exception: the event '" + e.eventName + "' has ended.");
            try {
                List<Schedule> list = model.schedule(viewer, e);   // DEFINED IN: model/EventScheduleModel.java -> ViewScheduleModel.schedule()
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


    /** Create a Schedule for event: validation (existence, range, overlap) before the domain is called. */
    public static class CreateScheduleController {
        private final CreateScheduleModel model = new CreateScheduleModel();
        // CALLED FROM: view/CreateScheduleView.java -> CreateScheduleView constructor
        public CreateScheduleModel model() { return model; }
        // CALLED FROM: view/CreateScheduleView.java -> CreateScheduleView constructor
        public boolean allowed() { return Access.activeLeader(Session.current); }

        public String blockedMessage() { return "Only a Group Leader with an active group can create schedules."; }
        // CALLED FROM: view/CreateScheduleView.java -> CreateScheduleView constructor
        public String check(Event event, LocalDate date, Integer hour, Integer minute, String activity, String desc) {
            if (!allowed()) return blockedMessage();
            if (event == null) return "Next: select the event framework.";
            if (event.hasEnded()) return "This event has ended - no schedule can be added.";
            if (date == null || date.isBefore(LocalDate.now())) return "The date must not be in the past.";
            if (date.isAfter(event.eventDate)) return "The date cannot be after the event date (" + event.eventDate + ").";
            if (hour == null || minute == null) return "Next: choose the start time.";
            if (Rules.clean(activity).length() < 3) return "Next: enter the activity (3-50 characters).";
            if (Rules.cleanText(desc).length() < 5) return "Next: enter a description (5-200 characters).";
            Schedule clash = model.conflict(event, date, LocalTime.of(hour, minute));   // DEFINED IN: model/EventScheduleModel.java -> CreateScheduleModel.conflict()
            if (clash != null) return "That time overlaps with '" + clash.activity + "' at " + clash.scheduleTime
                    + ". Entries must be " + Schedule.SLOT_MINUTES + " minutes apart.";
            return null;
        }
        // CALLED FROM: view/CreateScheduleView.java -> CreateScheduleView constructor
        public Result create(Event event, LocalDate date, Integer hour, Integer minute, String activity, String desc) {
            String problem = check(event, date, hour, minute, activity, desc);
            if (problem != null) return Result.fail(problem);
            try {
                int observers = event.observerCount();
                Schedule s = model.create((GroupLeader) Session.current, event, date, LocalTime.of(hour, minute),   // DEFINED IN: model/EventScheduleModel.java -> CreateScheduleModel.create()
                        Rules.clean(activity), Rules.cleanText(desc));
                return Result.ok("Schedule saved: " + s.activity + " on " + s.scheduleDate + " at " + s.scheduleTime
                        + ".\nAlert sent to " + observers + " group members.", s);
            } catch (RuntimeException ex) {
                return Result.fail("System error: " + ex.getMessage());
            }
        }
    }

}
