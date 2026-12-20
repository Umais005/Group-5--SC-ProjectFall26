package model;

import java.util.ArrayList;
import java.util.List;
import model.Groups.Area;
import model.Groups.Group;
import model.Support.Session;
import model.Users.GroupLeader;

/** GroupManagementModel: the functions of one screen, one nested class each. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class GroupManagementModel {
    /** Edit Group Details: domain access. */
    public static class EditGroupDetailsModel {
        public GroupLeader leader() { return (GroupLeader) Session.current; }
        // CALLED FROM: controller/GroupManagementController.java -> EditGroupDetailsController.check()
        public boolean nameTaken(Group g, String name) { return Session.facade.groupNameTaken(g.area, name, g); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.groupNameTaken()
        // CALLED FROM: controller/GroupManagementController.java -> EditGroupDetailsController.save()
        public void save(String name, String description) { Session.facade.editGroupDetails(leader(), name, description); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.editGroupDetails()
    }


    /** Retire Group: domain access. */
    public static class RetireGroupModel {
        public GroupLeader leader() { return (GroupLeader) Session.current; }
        // CALLED FROM: controller/GroupManagementController.java -> RetireGroupController.retire()
        public void retire(String reason) { Session.facade.retireGroup(leader(), reason); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.retireGroup()
    }


    /** Request Group Unlock: domain access. */
    public static class RequestGroupUnlockModel {
        public GroupLeader leader() { return (GroupLeader) Session.current; }
        // CALLED FROM: controller/GroupManagementController.java -> RequestGroupUnlockController.pending()
        public boolean pending(Group g) { return Session.facade.hasPendingUnlock(g); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.hasPendingUnlock()
        // CALLED FROM: controller/GroupManagementController.java -> RequestGroupUnlockController.submit()
        public Request submit(String reason) { return Session.facade.submitUnlockRequest(leader(), reason); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.submitUnlockRequest()
        // CALLED FROM: controller/GroupManagementController.java -> RequestGroupUnlockController.history()
        public List<Request> history(Group g) {
            List<Request> list = new ArrayList<>();
            for (Request r : Session.facade.getRequestsOf(leader())) if (r.isUnlock() && r.targetGroup == g) list.add(r);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getRequestsOf()
            return list;
        }
    }


    /** Request for Group Establishment: domain access. */
    public static class GroupEstablishmentRequestModel {
        public List<Area> areas() { return Session.facade.getAreas(); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getAreas()
        // CALLED FROM: controller/GroupManagementController.java -> GroupEstablishmentRequestController.check(); controller/GroupManagementController.java -> GroupEstablishmentRequestController.pending()
        public boolean pending(GroupLeader l) { return Session.facade.hasPendingRequest(l); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.hasPendingRequest()
        // CALLED FROM: controller/GroupManagementController.java -> GroupEstablishmentRequestController.check()
        public boolean nameTaken(Area a, String n) { return Session.facade.groupNameTaken(a, n); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.groupNameTaken()
        // CALLED FROM: controller/GroupManagementController.java -> GroupEstablishmentRequestController.submit()
        public Request submit(GroupLeader l, String name, Area a, String desc) { return Session.facade.submitGroupRequest(l, name, a, desc); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.submitGroupRequest()
        // CALLED FROM: controller/GroupManagementController.java -> GroupEstablishmentRequestController.history()
        public List<Request> history(GroupLeader l) { return Session.facade.getRequestsOf(l); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getRequestsOf()
    }

}
