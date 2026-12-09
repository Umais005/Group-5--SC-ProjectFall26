import java.util.List;

/** Request for Group Establishment: domain access. */
class GroupRequestModel {
    List<Area> areas() { return Session.facade.getAreas(); }

    boolean pending(GroupLeader l) { return Session.facade.hasPendingRequest(l); }

    boolean nameTaken(Area a, String n) { return Session.facade.groupNameTaken(a, n); }

    Request submit(GroupLeader l, String name, Area a, String desc) { return Session.facade.submitGroupRequest(l, name, a, desc); }

    List<Request> history(GroupLeader l) { return Session.facade.getRequestsOf(l); }
}
