package model;

import java.util.ArrayList;
import java.util.List;
import controller.Navigator;
import model.Support.Access;
import model.Support.Session;
import model.Users.GroupMember;
import model.Users.User;
import view.ScreenSpec;

/** Dashboard domain data: who is logged in, their alerts (Observer inbox) and the use case list. */
public class DashboardModel {
    // CALLED FROM: controller/DashboardController.java -> DashboardController.canOpen()
    public User user() { return Session.current; }

    public List<ScreenSpec> screens() { return Navigator.SCREENS; }

    public String summary() {
        User u = user();
        String place = u.area == null ? "" : "  |  Neighborhood: " + u.area.areaName;
        String group = Access.inGroup(u) ? "  |  Group: " + ((GroupMember) u).group.groupName : "  |  No group yet";
        if (Access.admin(u)) group = "";
        return "Signed in as " + u.name + " (" + u.role + ")" + place + group;
    }

    /** Latest alerts first, at most 8. */
    // CALLED FROM: controller/DashboardController.java -> DashboardController.alerts()
    public List<String> recentAlerts() {
        List<String> all = user().getInbox();
        List<String> result = new ArrayList<>();
        for (int i = all.size() - 1; i >= 0 && result.size() < 8; i--) result.add(all.get(i));
        return result;
    }
}

