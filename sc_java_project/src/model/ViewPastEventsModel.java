package model;

import java.util.ArrayList;
import java.util.List;
import model.Events.Event;
import model.Groups.Area;
import model.Support.Session;

/** View Past Events: domain access. Read-only history of events that have ended. */
public class ViewPastEventsModel {
    // CALLED FROM: controller/ViewPastEventsController.java -> ViewPastEventsController.filter(); controller/ViewPastEventsController.java -> ViewPastEventsController.types()
    public List<Event> events() { return Session.facade.getPastEvents(); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getPastEvents()
    // CALLED FROM: controller/ViewPastEventsController.java -> ViewPastEventsController.areas()
    public List<Area> areas() { return Session.facade.getAreas(); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getAreas()
}

