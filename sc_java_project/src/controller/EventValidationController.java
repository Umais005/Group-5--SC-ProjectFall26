package controller;

import model.EventValidationModel;
import model.Reports.EventReport;
import model.Result;
import model.Rules;
import model.Support.Access;
import model.Support.Session;
import model.Support.Status;
import model.Users.SiteAdmin;

/** Validate and review events: transaction checks (report must be submitted for a held event) and note limits. */
public class EventValidationController {
    private final EventValidationModel model = new EventValidationModel();
    // CALLED FROM: view/EventValidationView.java -> EventValidationView constructor
    public EventValidationModel model() { return model; }
    // CALLED FROM: view/EventValidationView.java -> EventValidationView constructor
    public boolean allowed() { return Access.admin(Session.current); }
    // CALLED FROM: view/EventValidationView.java -> EventValidationView constructor
    public boolean reviewable(EventReport r) {
        return r != null && r.isReviewable() && Status.HELD.equals(r.event.eventStatus);
    }

    /** null = ready to submit. */
    // CALLED FROM: view/EventValidationView.java -> EventValidationView constructor
    public String check(EventReport selected, String notes) {
        if (!allowed()) return "Only a Site Admin can validate event reports.";
        if (selected == null) return "Select a report from the list.";
        if (!reviewable(selected)) return "Report #" + selected.eReportID + " is '" + selected.eReportStatus + "' - nothing to review.";
        if (Rules.cleanText(notes).length() < 10) return "Next: add notes (10-300 characters).";
        return null;
    }
    // CALLED FROM: view/EventValidationView.java -> EventValidationView constructor
    public Result submit(EventReport selected, boolean approve, String notes) {
        String problem = check(selected, notes);
        if (problem != null) return Result.fail(problem);
        try {
            SiteAdmin admin = (SiteAdmin) Session.current;
            String clean = Rules.cleanText(notes);
            if (approve) {
                String rank = model.validate(admin, selected, clean);   // DEFINED IN: model/EventValidationModel.java -> EventValidationModel.validate()
                return Result.ok("Report #" + selected.eReportID + " validated and saved for ranking; sent back to the Group Leader.\n" + rank);
            }
            model.requestInfo(admin, selected, clean);   // DEFINED IN: model/EventValidationModel.java -> EventValidationModel.requestInfo()
            return Result.ok("Additional information requested from " + selected.author.name + ". Report status: Returned.");
        } catch (RuntimeException ex) {
            return Result.fail("System error: " + ex.getMessage());
        }
    }
    // CALLED FROM: view/EventValidationView.java -> EventValidationView constructor
    public String details(EventReport er) {
        return "Report ID: " + er.eReportID + " | Status: " + er.eReportStatus + "\n"
                + "Event: " + er.event.eventName + " (ID " + er.event.eventID + ", " + er.event.eventType + ", " + er.event.eventDate + ")\n"
                + "Group: " + er.event.group.groupName + " | Leader: " + er.author.name + "\n"
                + "Content: " + er.content
                + (er.feedback.isEmpty() ? "" : "\nPrevious admin notes: " + er.feedback);
    }
}

