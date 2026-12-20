package model;

import java.util.ArrayList;
import java.util.List;
import model.Groups.Area;
import model.Groups.Group;
import model.Groups.LeaderboardEntry;
import model.Support.Access;
import model.Support.Session;
import model.Support.Status;
import model.Users.GroupMember;
import model.Users.User;

/** View leader board: domain access. */
public class LeaderBoardModel {
    public static final String ALL_AREAS = "All Islamabad Sectors", ALL_TYPES = "All Types";
    // CALLED FROM: controller/LeaderBoardController.java -> LeaderBoardController.load()
    public List<String> areaNames() {
        List<String> list = new ArrayList<>();
        list.add(ALL_AREAS);
        for (Area a : Session.facade.getAreas()) list.add(a.areaName);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getAreas()
        return list;
    }
    // CALLED FROM: controller/LeaderBoardController.java -> LeaderBoardController.load()
    public List<String> eventTypes() {
        List<String> list = new ArrayList<>();
        list.add(ALL_TYPES);
        for (String t : Status.EVENT_TYPES) list.add(t);
        return list;
    }
    // CALLED FROM: controller/LeaderBoardController.java -> LeaderBoardController.load()
    public List<LeaderboardEntry> entries(String areaName, String type) {
        Area area = ALL_AREAS.equals(areaName) ? null : Session.facade.db().findArea(areaName);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.db()
        return Session.facade.getLeaderboard(area, ALL_TYPES.equals(type) ? null : type);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getLeaderboard()
    }
    // CALLED FROM: controller/LeaderBoardController.java -> LeaderBoardController.load()
    public Group groupOf(User u) { return Access.inGroup(u) ? ((GroupMember) u).group : null; }
}

