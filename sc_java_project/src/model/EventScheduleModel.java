package model;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;
import model.Events.Event;
import model.Events.Schedule;
import model.Groups.Group;
import model.Support.Access;
import model.Support.Session;
import model.Users.GroupLeader;
import model.Users.GroupMember;
import model.Users.User;

/** EventScheduleModel: the functions of one screen, one nested class each. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class EventScheduleModel {
    /** View event schedule: domain access. */
    public static class ViewScheduleModel {
        public List<Group> groupsOf(User u) {
            List<Group> list = new ArrayList<>();
            if (Access.inGroup(u)) list.addAll(((GroupMember) u).groups);   // every joined group
            return list;
        }

        public List<Event> eventsOf(Group g) { return Session.facade.getCurrentEvents(g); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getCurrentEvents()
        // CALLED FROM: controller/EventScheduleController.java -> ViewScheduleController.view()
        public List<Schedule> schedule(GroupMember viewer, Event e) { return Session.facade.viewSchedule(viewer, e); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.viewSchedule()
    }


    /** Create a Schedule for event: domain access. */
    public static class CreateScheduleModel {
        /** Events of the leader's group that have not ended yet. */
        public List<Event> openEvents(GroupLeader leader) {
            List<Event> list = new ArrayList<>();
            for (Event e : Session.facade.getEventsForGroup(leader.group)) if (!e.hasEnded()) list.add(e);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getEventsForGroup()
            return list;
        }
        // CALLED FROM: controller/EventScheduleController.java -> CreateScheduleController.check()
        public Schedule conflict(Event e, LocalDate d, LocalTime t) { return Session.facade.findScheduleConflict(e, d, t); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.findScheduleConflict()
        // CALLED FROM: controller/EventScheduleController.java -> CreateScheduleController.create()
        public Schedule create(GroupLeader leader, Event e, LocalDate d, LocalTime t, String activity, String desc) {
            return Session.facade.createSchedule(leader, e, d, t, activity, desc);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.createSchedule()
        }
    }

}
