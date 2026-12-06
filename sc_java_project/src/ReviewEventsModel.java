import java.util.List;

/** Validate and review events: domain access. */
class ReviewEventsModel {
    List<EventReport> reports() { return Session.facade.getEventReports(); }

    String validate(SiteAdmin admin, EventReport r, String notes) { return Session.facade.validateEventReport(admin, r, notes); }

    void requestInfo(SiteAdmin admin, EventReport r, String notes) { Session.facade.requestAdditionalInfo(admin, r, notes); }
}
