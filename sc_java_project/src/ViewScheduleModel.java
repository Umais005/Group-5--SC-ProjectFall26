import java.util.ArrayList;
import java.util.List;

/** View event schedule: domain access. */
class ViewScheduleModel {
    List<Group> groupsOf(User u) {
        List<Group> list = new ArrayList<>();
        if (Access.inGroup(u)) list.add(((GroupMember) u).group);
        return list;
    }

    List<Event> eventsOf(Group g) { return Session.facade.getEventsForGroup(g); }

    List<Schedule> schedule(GroupMember viewer, Event e) { return Session.facade.viewSchedule(viewer, e); }
}
