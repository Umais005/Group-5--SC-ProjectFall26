package model;

import java.util.List;
import model.Groups.Area;
import model.Groups.Group;
import model.Support.Session;
import model.Users.SiteAdmin;

/** GroupAdministrationModel: the functions of one screen, one nested class each. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class GroupAdministrationModel {
    /** Review Group Requests: domain access (establishment and unlock requests). */
    public static class ReviewGroupRequestsModel {
        public SiteAdmin admin() { return (SiteAdmin) Session.current; }
        // CALLED FROM: controller/GroupAdministrationController.java -> ReviewGroupRequestsController.pending()
        public List<Request> pending() { return Session.facade.getPendingRequests(); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getPendingRequests()
        // CALLED FROM: controller/GroupAdministrationController.java -> ReviewGroupRequestsController.decide()
        public Group decide(Request r, boolean approve, String note) { return Session.facade.decideGroupRequest(admin(), r, approve, note); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.decideGroupRequest()
    }


    /** Lock Inactive Groups: domain access. */
    public static class LockInactiveGroupsModel {
        public SiteAdmin admin() { return (SiteAdmin) Session.current; }
        // CALLED FROM: controller/GroupAdministrationController.java -> LockInactiveGroupsController.inactive()
        public List<Group> inactive(int days) { return Session.facade.getInactiveGroups(days); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getInactiveGroups()
        // CALLED FROM: controller/GroupAdministrationController.java -> LockInactiveGroupsController.lock()
        public void lock(List<Group> groups, String reason) { Session.facade.lockGroups(admin(), groups, reason); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.lockGroups()
    }


    /** Add Area: domain access. */
    public static class AddAreaModel {
        public SiteAdmin admin() { return (SiteAdmin) Session.current; }
        // CALLED FROM: controller/GroupAdministrationController.java -> AddAreaController.areas()
        public List<Area> areas() { return Session.facade.getAreas(); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getAreas()
        // CALLED FROM: controller/GroupAdministrationController.java -> AddAreaController.check()
        public boolean nameTaken(String name) { return Session.facade.areaNameTaken(name); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.areaNameTaken()
        // CALLED FROM: controller/GroupAdministrationController.java -> AddAreaController.add()
        public Area add(String name, String location) { return Session.facade.addArea(admin(), name, location); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.addArea()
    }

}
