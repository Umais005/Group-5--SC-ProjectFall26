package controller;

import java.util.ArrayList;
import java.util.List;
import model.Events.Event;
import model.Groups.Area;
import model.Groups.Group;
import model.Support.Access;
import model.Support.Session;
import model.Support.Status;
import model.ViewPastGroupsModel;

/** View Past Groups: filtering and the text of the detail pane. Every logged-in user may look. */
public class ViewPastGroupsController {
    private final ViewPastGroupsModel model = new ViewPastGroupsModel();
    // CALLED FROM: view/ViewPastGroupsView.java -> ViewPastGroupsView constructor
    public boolean allowed() { return Access.loggedIn(Session.current); }
    // CALLED FROM: view/ViewPastGroupsView.java -> ViewPastGroupsView constructor
    public List<Area> areas() { return model.areas(); }   // DEFINED IN: model/ViewPastGroupsModel.java -> ViewPastGroupsModel.areas()
    // CALLED FROM: view/ViewPastGroupsView.java -> ViewPastGroupsView constructor
    public List<Group> filter(Area area) {
        List<Group> result = new ArrayList<>();
        if (!allowed()) return result;
        for (Group g : model.groups()) {   // DEFINED IN: model/ViewPastGroupsModel.java -> ViewPastGroupsModel.groups()
            if (area != null && (g.area == null || !area.areaID.equals(g.area.areaID))) continue;
            result.add(g);
        }
        return result;
    }
    // CALLED FROM: view/ViewPastGroupsView.java -> ViewPastGroupsView constructor
    public String leaderOf(Group g) { return g.leader == null ? "-" : g.leader.name; }
    // CALLED FROM: view/ViewPastGroupsView.java -> ViewPastGroupsView constructor
    public int validatedEvents(Group g) {
        int n = 0;
        for (Event e : g.events) if (Status.VALIDATED.equals(e.eventStatus)) n++;
        return n;
    }
    // CALLED FROM: view/ViewPastGroupsView.java -> ViewPastGroupsView constructor
    public String detail(Group g) {
        if (g == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append(g.groupName).append(" - ").append(g.area == null ? "-" : g.area.areaName).append('\n');
        sb.append("Established: ").append(g.createdDate).append("   Retired: ").append(g.retiredDate)
          .append("   Members at retirement: ").append(g.membersAtRetirement).append('\n');
        sb.append("Description: ").append(g.description.isEmpty() ? "-" : g.description).append('\n');
        sb.append("Retired because: ").append(g.retireReason.isEmpty() ? "-" : g.retireReason).append('\n');
        sb.append("Events (").append(g.events.size()).append("):\n");
        for (Event e : g.events) sb.append("  ").append(e.eventDate).append("  ").append(e.eventName).append("  [").append(e.eventStatus).append("]\n");
        return sb.toString();
    }
}

