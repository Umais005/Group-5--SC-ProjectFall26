package model;

import java.util.List;
import model.Groups.Area;
import model.Groups.Group;
import model.Support.Session;

/** View Past Groups: domain access. Read-only history of retired groups. */
public class ViewPastGroupsModel {
    // CALLED FROM: controller/ViewPastGroupsController.java -> ViewPastGroupsController.filter()
    public List<Group> groups() { return Session.facade.getPastGroups(); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getPastGroups()
    // CALLED FROM: controller/ViewPastGroupsController.java -> ViewPastGroupsController.areas()
    public List<Area> areas() { return Session.facade.getAreas(); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getAreas()
}

