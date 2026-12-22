package controller;

import java.util.ArrayList;
import java.util.List;
import model.Events.Event;
import model.GroupManagementModel.EditGroupDetailsModel;
import model.GroupManagementModel.GroupEstablishmentRequestModel;
import model.GroupManagementModel.RequestGroupUnlockModel;
import model.GroupManagementModel.RetireGroupModel;
import model.Groups.Area;
import model.Groups.Group;
import model.Request;
import model.Result;
import model.Rules;
import model.Support.Access;
import model.Support.Session;
import model.Users.GroupLeader;

/** GroupManagementController: the functions of one screen, one nested class each. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class GroupManagementController {
    /** Edit Group Details: name and description rules are the same as in the establishment request. */
    public static class EditGroupDetailsController {
        private final EditGroupDetailsModel model = new EditGroupDetailsModel();
        // CALLED FROM: view/EditGroupDetailsView.java -> EditGroupDetailsView constructor
        public boolean allowed() { return Access.leaderWithGroup(Session.current); }
        // CALLED FROM: view/EditGroupDetailsView.java -> EditGroupDetailsView constructor
        public String blockedMessage() { return "Only a Group Leader who has a group can edit its details."; }
        // CALLED FROM: view/EditGroupDetailsView.java -> EditGroupDetailsView constructor
        public Group group() { return allowed() ? ((GroupLeader) Session.current).group : null; }
        // CALLED FROM: view/EditGroupDetailsView.java -> EditGroupDetailsView constructor
        public String check(String name, String desc) {
            if (!allowed()) return blockedMessage();
            String n = Rules.clean(name), d = Rules.cleanText(desc);
            if (n.length() < 3) return "Next: enter the group name (3-50 characters).";
            if (!Rules.TITLE_FINAL.matcher(n).matches()) return "Group name may only have letters, digits, spaces and -.";
            if (d.length() < 10) return "Next: describe the group's purpose (10-300 characters).";
            Group g = group();
            if (model.nameTaken(g, n)) return "A group with this name already exists in " + g.area.areaName + ".";   // DEFINED IN: model/GroupManagementModel.java -> EditGroupDetailsModel.nameTaken()
            if (n.equals(g.groupName) && d.equals(g.description)) return "Nothing has been changed yet.";
            return null;
        }
        // CALLED FROM: view/EditGroupDetailsView.java -> EditGroupDetailsView constructor
        public Result save(String name, String desc) {
            String problem = check(name, desc);
            if (problem != null) return Result.fail(problem);
            try {
                model.save(Rules.clean(name), Rules.cleanText(desc));   // DEFINED IN: model/GroupManagementModel.java -> EditGroupDetailsModel.save()
                return Result.ok("The group details were saved.");
            } catch (RuntimeException ex) {
                return Result.fail(ex.getMessage());
            }
        }
    }


    /** Retire Group: the leader must give a reason and type the group name before the group is retired. */
    public static class RetireGroupController {
        private final RetireGroupModel model = new RetireGroupModel();
        // CALLED FROM: view/RetireGroupView.java -> RetireGroupView constructor
        public boolean allowed() { return Access.leaderWithGroup(Session.current); }
        // CALLED FROM: view/RetireGroupView.java -> RetireGroupView constructor
        public String blockedMessage() { return "Only a Group Leader who has a group can retire it."; }

        public Group group() { return allowed() ? ((GroupLeader) Session.current).group : null; }

        /** What retiring will cause. */
        // CALLED FROM: view/RetireGroupView.java -> RetireGroupView constructor
        public String consequences() {
            Group g = group();
            if (g == null) return "";
            int upcoming = 0, registered = 0;
            for (Event e : g.events) {
                if (e.isCurrent()) {
                    upcoming++;
                    registered += e.participantCount();
                }
            }
            return "Group: " + g.groupName + " (" + g.area.areaName + ") - " + g.groupStatus + "\n"
                    + "Members who will be released: " + (g.members.size() - 1) + " (they become plain users and may join another group)\n"
                    + "Upcoming events that will be cancelled: " + upcoming + " (" + registered + " registrations refunded)\n"
                    + "The group moves to the past groups list. You stay a Group Leader and may request a new group.";
        }
        // CALLED FROM: view/RetireGroupView.java -> RetireGroupView constructor
        public String check(String reason, String typedName) {
            if (!allowed()) return blockedMessage();
            if (Rules.cleanText(reason).length() < 10) return "Next: give the reason (10-200 characters).";
            if (!Rules.clean(typedName).equalsIgnoreCase(group().groupName)) return "Next: type the group name exactly to confirm.";
            return null;
        }
        // CALLED FROM: view/RetireGroupView.java -> RetireGroupView constructor
        public Result retire(String reason, String typedName) {
            String problem = check(reason, typedName);
            if (problem != null) return Result.fail(problem);
            try {
                String name = group().groupName;
                model.retire(Rules.cleanText(reason));   // DEFINED IN: model/GroupManagementModel.java -> RetireGroupModel.retire()
                return Result.ok("Group '" + name + "' was retired. You can now request a new group.");
            } catch (RuntimeException ex) {
                return Result.fail(ex.getMessage());
            }
        }
    }


    /** Request Group Unlock: only the leader of a locked group, one waiting request at a time. */
    public static class RequestGroupUnlockController {
        private final RequestGroupUnlockModel model = new RequestGroupUnlockModel();
        // CALLED FROM: view/RequestGroupUnlockView.java -> RequestGroupUnlockView constructor
        public boolean allowed() { return Access.lockedLeader(Session.current); }

        public String blockedMessage() { return "Your group is not locked, so there is nothing to unlock."; }
        // CALLED FROM: view/RequestGroupUnlockView.java -> RequestGroupUnlockView constructor
        public Group group() { return allowed() ? ((GroupLeader) Session.current).group : null; }
        // CALLED FROM: view/RequestGroupUnlockView.java -> RequestGroupUnlockView constructor
        public String lockInfo() {
            Group g = group();
            return g == null ? "" : "Locked on " + g.lockedDate + ": " + g.lockReason;
        }
        // CALLED FROM: view/RequestGroupUnlockView.java -> RequestGroupUnlockView constructor
        public List<Request> history() { return allowed() ? model.history(group()) : new ArrayList<Request>(); }   // DEFINED IN: model/GroupManagementModel.java -> RequestGroupUnlockModel.history()
        // CALLED FROM: view/RequestGroupUnlockView.java -> RequestGroupUnlockView constructor
        public boolean pending() { return allowed() && model.pending(group()); }   // DEFINED IN: model/GroupManagementModel.java -> RequestGroupUnlockModel.pending()
        // CALLED FROM: view/RequestGroupUnlockView.java -> RequestGroupUnlockView constructor
        public String check(String reason) {
            if (!allowed()) return blockedMessage();
            if (pending()) return "An unlock request is already waiting for the Site Admin.";
            if (Rules.cleanText(reason).length() < 10) return "Next: explain how the group will become active again (10-300 characters).";
            return null;
        }
        // CALLED FROM: view/RequestGroupUnlockView.java -> RequestGroupUnlockView constructor
        public Result submit(String reason) {
            String problem = check(reason);
            if (problem != null) return Result.fail(problem);
            try {
                Request r = model.submit(Rules.cleanText(reason));   // DEFINED IN: model/GroupManagementModel.java -> RequestGroupUnlockModel.submit()
                return Result.ok("Unlock request #" + r.requestID + " was sent to the Site Admin.", r);
            } catch (RuntimeException ex) {
                return Result.fail(ex.getMessage());
            }
        }
    }


    /** Request for Group Establishment: validation (name format, uniqueness, one pending request). */
    public static class GroupEstablishmentRequestController {
        private final GroupEstablishmentRequestModel model = new GroupEstablishmentRequestModel();
        // CALLED FROM: view/GroupEstablishmentRequestView.java -> GroupEstablishmentRequestView constructor
        public GroupEstablishmentRequestModel model() { return model; }
        // CALLED FROM: view/GroupEstablishmentRequestView.java -> GroupEstablishmentRequestView constructor
        public boolean allowed() { return Access.leaderWithoutGroup(Session.current); }

        public String blockedMessage() { return "Only a Group Leader who has no group yet can request a new group."; }

        public GroupLeader me() { return (GroupLeader) Session.current; }
        // CALLED FROM: view/GroupEstablishmentRequestView.java -> GroupEstablishmentRequestView constructor
        public boolean pending() { return allowed() && model.pending(me()); }   // DEFINED IN: model/GroupManagementModel.java -> GroupEstablishmentRequestModel.pending()
        // CALLED FROM: view/GroupEstablishmentRequestView.java -> GroupEstablishmentRequestView constructor
        public List<Request> history() { return allowed() ? model.history(me()) : new java.util.ArrayList<>(); }   // DEFINED IN: model/GroupManagementModel.java -> GroupEstablishmentRequestModel.history()
        // CALLED FROM: view/GroupEstablishmentRequestView.java -> GroupEstablishmentRequestView constructor
        public String check(String name, Area area, String desc) {
            if (!allowed()) return blockedMessage();
            if (model.pending(me())) return "You already have a request waiting for review.";   // DEFINED IN: model/GroupManagementModel.java -> GroupEstablishmentRequestModel.pending()
            String n = Rules.clean(name), d = Rules.cleanText(desc);
            if (n.length() < 3) return "Next: enter the group name (3-50 characters).";
            if (!Rules.TITLE_FINAL.matcher(n).matches()) return "Group name may only have letters, digits, spaces and -.";
            if (area == null) return "Next: choose the neighborhood.";
            if (model.nameTaken(area, n)) return "A group with this name already exists in " + area.areaName + ".";   // DEFINED IN: model/GroupManagementModel.java -> GroupEstablishmentRequestModel.nameTaken()
            if (d.length() < 10) return "Next: describe the group's purpose (10-300 characters).";
            return null;
        }
        // CALLED FROM: view/GroupEstablishmentRequestView.java -> GroupEstablishmentRequestView constructor
        public Result submit(String name, Area area, String desc) {
            String problem = check(name, area, desc);
            if (problem != null) return Result.fail(problem);
            try {
                Request r = model.submit(me(), Rules.clean(name), area, Rules.cleanText(desc));   // DEFINED IN: model/GroupManagementModel.java -> GroupEstablishmentRequestModel.submit()
                return Result.ok("Request #" + r.requestID + " for '" + r.groupName + "' was submitted (status: " + r.requestStatus + "). A Site Admin will review it.", r);
            } catch (RuntimeException ex) {
                return Result.fail("Could not submit the request: " + ex.getMessage());
            }
        }
    }

}
