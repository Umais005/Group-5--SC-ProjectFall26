package model;

import java.util.List;
import model.Reports.EventReport;
import model.Support.Session;
import model.Users.SiteAdmin;

/** Validate and review events: domain access. */
public class EventValidationModel {
    public List<EventReport> reports() { return Session.facade.getEventReports(); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getEventReports()
    // CALLED FROM: controller/EventValidationController.java -> EventValidationController.submit()
    public String validate(SiteAdmin admin, EventReport r, String notes) { return Session.facade.validateEventReport(admin, r, notes); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.validateEventReport()
    // CALLED FROM: controller/EventValidationController.java -> EventValidationController.submit()
    public void requestInfo(SiteAdmin admin, EventReport r, String notes) { Session.facade.requestAdditionalInfo(admin, r, notes); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.requestAdditionalInfo()
}

