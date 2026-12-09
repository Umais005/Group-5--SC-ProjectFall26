import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Create a Schedule for event: domain access. */
class CreateScheduleModel {
    /** Events of the leader's group that have not ended yet. */
    List<Event> openEvents(GroupLeader leader) {
        List<Event> list = new ArrayList<>();
        for (Event e : Session.facade.getEventsForGroup(leader.group)) if (!e.hasEnded()) list.add(e);
        return list;
    }

    Schedule conflict(Event e, LocalDate d, LocalTime t) { return Session.facade.findScheduleConflict(e, d, t); }

    Schedule create(GroupLeader leader, Event e, LocalDate d, LocalTime t, String activity, String desc) {
        return Session.facade.createSchedule(leader, e, d, t, activity, desc);
    }
}
