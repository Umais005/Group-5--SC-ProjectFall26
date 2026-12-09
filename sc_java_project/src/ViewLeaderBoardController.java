import java.util.List;

/** View leader board: filter selections are checked against the allowed lists (barricade) before ranking. */
class ViewLeaderBoardController {
    private final ViewLeaderBoardModel model = new ViewLeaderBoardModel();

    ViewLeaderBoardModel model() { return model; }

    boolean allowed() { return Access.inGroup(Session.current); }

    String blockedMessage() { return "You must be part of a group to view the leader board."; }

    Result load(String area, String type) {
        if (!allowed()) return Result.fail(blockedMessage());
        if (area == null || type == null) return Result.fail("Filter selection cannot be empty.");
        if (!model.areaNames().contains(area)) return Result.fail("Invalid neighborhood selected.");
        if (!model.eventTypes().contains(type)) return Result.fail("Invalid event type selected.");
        try {
            List<LeaderboardEntry> list = model.entries(area, type);
            Group mine = model.groupOf(Session.current);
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
