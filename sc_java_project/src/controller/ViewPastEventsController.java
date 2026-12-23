package controller;

import java.util.ArrayList;
import java.util.List;
import model.Events.Event;
import model.Groups.Area;
import model.Support.Access;
import model.Support.Session;
import model.Support.Status;
import model.ViewPastEventsModel;

/** View Past Events: filtering and the text of the detail pane. Every logged-in user may look. */
public class ViewPastEventsController {
    public static final String ALL = "All";
    private final ViewPastEventsModel model = new ViewPastEventsModel();
    // CALLED FROM: view/ViewPastEventsView.java -> ViewPastEventsView constructor
    public boolean allowed() { return Access.loggedIn(Session.current); }
    // CALLED FROM: view/ViewPastEventsView.java -> ViewPastEventsView constructor
    public List<Area> areas() { return model.areas(); }   // DEFINED IN: model/ViewPastEventsModel.java -> ViewPastEventsModel.areas()
    // CALLED FROM: view/ViewPastEventsView.java -> ViewPastEventsView constructor
    public List<String> types() {
        List<String> t = new ArrayList<>();
        for (Event e : model.events()) if (!t.contains(e.eventType)) t.add(e.eventType);   // DEFINED IN: model/ViewPastEventsModel.java -> ViewPastEventsModel.events()
        java.util.Collections.sort(t);
        return t;
    }
    // CALLED FROM: view/ViewPastEventsView.java -> ViewPastEventsView constructor
    public List<Event> filter(Area area, String type, String status) {
        List<Event> result = new ArrayList<>();
        if (!allowed()) return result;
        for (Event e : model.events()) {   // DEFINED IN: model/ViewPastEventsModel.java -> ViewPastEventsModel.events()
            if (area != null && (e.location == null || !area.areaID.equals(e.location.areaID))) continue;
            if (type != null && !ALL.equals(type) && !type.equals(e.eventType)) continue;
            if (status != null && !ALL.equals(status) && !status.equals(e.eventStatus)) continue;
            result.add(e);
        }
        return result;
    }
    // CALLED FROM: view/ViewPastEventsView.java -> ViewPastEventsView constructor
    public String groupOf(Event e) { return e.group == null ? "-" : e.group.groupName + (e.group.isRetired() ? " (retired)" : ""); }
    // CALLED FROM: view/ViewPastEventsView.java -> ViewPastEventsView constructor
    public String areaOf(Event e) { return e.location == null ? "-" : e.location.areaName; }
    // CALLED FROM: view/ViewPastEventsView.java -> ViewPastEventsView constructor
    public String detail(Event e) {
        if (e == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append(e.eventName).append(" (").append(e.eventType).append(") - ").append(e.eventStatus).append('\n');
        sb.append("Date: ").append(e.eventDate).append("   Venue: ").append(e.venue).append("   Fee: Rs. ").append(e.eventFee.toPlainString()).append('\n');
        sb.append("Group: ").append(groupOf(e)).append("   Area: ").append(areaOf(e)).append('\n');
        sb.append("Description: ").append(e.eventDescription).append('\n');
        sb.append("Items: ").append(e.items.isEmpty() ? "none" : e.items.size() + " planned").append("   Participants: ").append(e.participantCount())
          .append("   Media files: ").append(e.media.size()).append('\n');
        if (Status.CANCELLED.equals(e.eventStatus)) sb.append("Cancelled because: ").append(e.cancelReason.isEmpty() ? "-" : e.cancelReason).append('\n');
        else if (e.report == null) sb.append("Event report: not submitted\n");
        else sb.append("Event report: ").append(e.report.eReportStatus).append(" (").append(e.report.eReportDate).append(")\n")
               .append(e.report.content.isEmpty() ? "" : e.report.content + "\n");
        return sb.toString();
    }
}

