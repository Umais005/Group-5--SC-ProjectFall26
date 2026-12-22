package controller;

import java.util.List;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import model.GroupAdministrationModel.AddAreaModel;
import model.GroupAdministrationModel.LockInactiveGroupsModel;
import model.GroupAdministrationModel.ReviewGroupRequestsModel;
import model.Groups.Area;
import model.Groups.Group;
import model.Request;
import model.Result;
import model.Rules;
import model.Support.Access;
import model.Support.Session;

/** GroupAdministrationController: the functions of one screen, one nested class each. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class GroupAdministrationController {
    /** Review Group Requests: a rejection needs a reason; an optional note must be meaningful (10-300 characters). */
    public static class ReviewGroupRequestsController {
        private final ReviewGroupRequestsModel model = new ReviewGroupRequestsModel();
        // CALLED FROM: view/ReviewGroupRequestsView.java -> ReviewGroupRequestsView constructor
        public boolean allowed() { return Access.admin(Session.current); }

        public String blockedMessage() { return "Only a Site Admin can review group requests."; }
        // CALLED FROM: view/ReviewGroupRequestsView.java -> ReviewGroupRequestsView constructor
        public List<Request> pending() { return allowed() ? model.pending() : new java.util.ArrayList<Request>(); }   // DEFINED IN: model/GroupAdministrationModel.java -> ReviewGroupRequestsModel.pending()
        // CALLED FROM: view/ReviewGroupRequestsView.java -> ReviewGroupRequestsView constructor
        public String details(Request r) {
            String s = "Request #" + r.requestID + " | " + r.requestType + " | " + r.requestDate + "\n"
                    + "Group: " + r.groupName + " (" + r.area.areaName + ") | Leader: " + r.requester.name + "\n"
                    + "Reason / description: " + r.description;
            if (r.isUnlock()) s += "\nLocked on " + r.targetGroup.lockedDate + ": " + r.targetGroup.lockReason;
            return s;
        }
        // CALLED FROM: view/ReviewGroupRequestsView.java -> ReviewGroupRequestsView constructor
        public String check(Request r, boolean approve, String note) {
            if (!allowed()) return blockedMessage();
            if (r == null) return "Select a request from the list.";
            if (!r.isPending()) return "This request was already decided.";
            int len = Rules.cleanText(note).length();
            if (!approve && len < 10) return "Next: give the reason for rejecting (10-300 characters).";
            if (approve && len > 0 && len < 10) return "A note must have at least 10 characters (or leave it empty).";
            return null;
        }
        // CALLED FROM: view/ReviewGroupRequestsView.java -> ReviewGroupRequestsView constructor
        public Result decide(Request r, boolean approve, String note) {
            String problem = check(r, approve, note);
            if (problem != null) return Result.fail(problem);
            try {
                Group g = model.decide(r, approve, Rules.cleanText(note));   // DEFINED IN: model/GroupAdministrationModel.java -> ReviewGroupRequestsModel.decide()
                if (!approve) return Result.ok("Request #" + r.requestID + " was rejected. The leader has been alerted.");
                return Result.ok(r.isUnlock() ? "Group '" + r.groupName + "' is unlocked again."
                        : "Group '" + g.groupName + "' was established (ID " + g.groupID + ") with " + r.requester.name + " as leader.");
            } catch (RuntimeException ex) {
                return Result.fail(ex.getMessage());
            }
        }
    }


    /** Lock Inactive Groups: the inactivity limit comes from a fixed list; at least one group and a reason are needed. */
    public static class LockInactiveGroupsController {
        public static final Integer[] LIMITS = {30, 60, 90, 180};
        private final LockInactiveGroupsModel model = new LockInactiveGroupsModel();
        // CALLED FROM: view/LockInactiveGroupsView.java -> LockInactiveGroupsView constructor
        public boolean allowed() { return Access.admin(Session.current); }

        public String blockedMessage() { return "Only a Site Admin can lock groups."; }
        // CALLED FROM: view/LockInactiveGroupsView.java -> LockInactiveGroupsView constructor
        public List<Group> inactive(int days) {
            return allowed() && java.util.Arrays.asList(LIMITS).contains(days) ? model.inactive(days) : new java.util.ArrayList<Group>();   // DEFINED IN: model/GroupAdministrationModel.java -> LockInactiveGroupsModel.inactive()
        }
        // CALLED FROM: view/LockInactiveGroupsView.java -> LockInactiveGroupsView constructor
        public long daysInactive(Group g) { return ChronoUnit.DAYS.between(g.lastActivityDate(), LocalDate.now()); }
        // CALLED FROM: view/LockInactiveGroupsView.java -> LockInactiveGroupsView constructor
        public String check(List<Group> selected, String reason) {
            if (!allowed()) return blockedMessage();
            if (selected == null || selected.isEmpty()) return "Select at least one group from the list.";
            if (Rules.cleanText(reason).length() < 10) return "Next: give the reason (10-200 characters).";
            return null;
        }
        // CALLED FROM: view/LockInactiveGroupsView.java -> LockInactiveGroupsView constructor
        public Result lock(List<Group> selected, String reason) {
            String problem = check(selected, reason);
            if (problem != null) return Result.fail(problem);
            try {
                model.lock(selected, Rules.cleanText(reason));   // DEFINED IN: model/GroupAdministrationModel.java -> LockInactiveGroupsModel.lock()
                return Result.ok(selected.size() + " group(s) locked. Their members have been alerted.");
            } catch (RuntimeException ex) {
                return Result.fail(ex.getMessage());
            }
        }
    }


    /** Add Area: name (letters, digits, spaces, -) must be new; location text 5-60 characters. */
    public static class AddAreaController {
        private final AddAreaModel model = new AddAreaModel();
        // CALLED FROM: view/AddAreaView.java -> AddAreaView constructor
        public boolean allowed() { return Access.admin(Session.current); }

        public String blockedMessage() { return "Only a Site Admin can add neighborhoods."; }
        // CALLED FROM: view/AddAreaView.java -> AddAreaView constructor
        public List<Area> areas() { return model.areas(); }   // DEFINED IN: model/GroupAdministrationModel.java -> AddAreaModel.areas()
        // CALLED FROM: view/AddAreaView.java -> AddAreaView constructor
        public String check(String name, String location) {
            if (!allowed()) return blockedMessage();
            String n = Rules.clean(name), l = Rules.clean(location);
            if (n.length() < 3) return "Next: enter the neighborhood name (3-30 characters).";
            if (!Rules.TITLE_FINAL.matcher(n).matches()) return "Name may only have letters, digits, spaces and -.";
            if (model.nameTaken(n)) return "A neighborhood named '" + n + "' already exists.";   // DEFINED IN: model/GroupAdministrationModel.java -> AddAreaModel.nameTaken()
            if (l.length() < 5) return "Next: describe the location (5-60 characters).";
            return null;
        }
        // CALLED FROM: view/AddAreaView.java -> AddAreaView constructor
        public Result add(String name, String location) {
            String problem = check(name, location);
            if (problem != null) return Result.fail(problem);
            try {
                Area a = model.add(Rules.clean(name), Rules.clean(location));   // DEFINED IN: model/GroupAdministrationModel.java -> AddAreaModel.add()
                return Result.ok("Neighborhood '" + a.areaName + "' was added (ID " + a.areaID + ").", a);
            } catch (RuntimeException ex) {
                return Result.fail(ex.getMessage());
            }
        }
    }

}
