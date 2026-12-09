import java.util.ArrayList;
import java.util.List;

/** View leader board: domain access. */
class ViewLeaderBoardModel {
    static final String ALL_AREAS = "All Islamabad Sectors", ALL_TYPES = "All Types";

    List<String> areaNames() {
        List<String> list = new ArrayList<>();
        list.add(ALL_AREAS);
        for (Area a : Session.facade.getAreas()) list.add(a.areaName);
        return list;
    }

    List<String> eventTypes() {
        List<String> list = new ArrayList<>();
        list.add(ALL_TYPES);
        for (String t : Status.EVENT_TYPES) list.add(t);
        return list;
    }

    List<LeaderboardEntry> entries(String areaName, String type) {
        Area area = ALL_AREAS.equals(areaName) ? null : Session.facade.db().findArea(areaName);
        return Session.facade.getLeaderboard(area, ALL_TYPES.equals(type) ? null : type);
    }

    Group groupOf(User u) { return Access.inGroup(u) ? ((GroupMember) u).group : null; }
}
