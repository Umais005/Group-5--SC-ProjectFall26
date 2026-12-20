package controller;

import java.util.List;
import model.Groups.Group;
import model.Groups.LeaderboardEntry;
import model.LeaderBoardModel;
import model.Result;
import model.Support.Access;
import model.Support.Session;

/** View leader board: filter selections are checked against the allowed lists (barricade) before ranking. */
public class LeaderBoardController {
    private final LeaderBoardModel model = new LeaderBoardModel();
    // CALLED FROM: view/LeaderBoardView.java -> LeaderBoardView constructor
    public LeaderBoardModel model() { return model; }
    // CALLED FROM: view/LeaderBoardView.java -> LeaderBoardView constructor
    public boolean allowed() { return Access.inGroup(Session.current); }
    // CALLED FROM: view/LeaderBoardView.java -> LeaderBoardView constructor
    public String blockedMessage() { return "You must be part of a group to view the leader board."; }
    // CALLED FROM: view/LeaderBoardView.java -> LeaderBoardView constructor
    public Result load(String area, String type) {
        if (!allowed()) return Result.fail(blockedMessage());
        if (area == null || type == null) return Result.fail("Filter selection cannot be empty.");
        if (!model.areaNames().contains(area)) return Result.fail("Invalid neighborhood selected.");   // DEFINED IN: model/LeaderBoardModel.java -> LeaderBoardModel.areaNames()
        if (!model.eventTypes().contains(type)) return Result.fail("Invalid event type selected.");   // DEFINED IN: model/LeaderBoardModel.java -> LeaderBoardModel.eventTypes()
        try {
            List<LeaderboardEntry> list = model.entries(area, type);   // DEFINED IN: model/LeaderBoardModel.java -> LeaderBoardModel.entries()
            Group mine = model.groupOf(Session.current);   // DEFINED IN: model/LeaderBoardModel.java -> LeaderBoardModel.groupOf()
            String standing = "Your group is not in this selection.";
            for (LeaderboardEntry e : list) {
                if (e.group == mine) standing = "Your group '" + mine.groupName + "' is ranked #" + e.rank + " of " + list.size() + " (score " + e.score + ").";
            }
            return Result.ok(standing, list);
        } catch (RuntimeException ex) {
            return Result.fail("Exception: system outage or failure - " + ex.getMessage());
        }
    }
}

