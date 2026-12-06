/** Validate and review events: transaction checks (report must be submitted for a held event) and note limits. */
class ReviewEventsController {
    private final ReviewEventsModel model = new ReviewEventsModel();

    ReviewEventsModel model() { return model; }

    boolean allowed() { return Access.admin(Session.current); }

    boolean reviewable(EventReport r) {
        return r != null && r.isReviewable() && Status.HELD.equals(r.event.eventStatus);
    }

    /** null = ready to submit. */
    String check(EventReport selected, String notes) {
        if (!allowed()) return "Only a Site Admin can validate event reports.";
        if (selected == null) return "Select a report from the list.";
        if (!reviewable(selected)) return "Report #" + selected.eReportID + " is '" + selected.eReportStatus + "' - nothing to review.";
        if (Rules.cleanText(notes).length() < 10) return "Next: add notes (10-300 characters).";
        return null;
    }

    Result submit(EventReport selected, boolean approve, String notes) {
        String problem = check(selected, notes);
        if (problem != null) return Result.fail(problem);
        try {
            SiteAdmin admin = (SiteAdmin) Session.current;
            String clean = Rules.cleanText(notes);
            if (approve) {
                String rank = model.validate(admin, selected, clean);
                return Result.ok("Report #" + selected.eReportID + " validated and saved for ranking; sent back to the Group Leader.\n" + rank);
            }
            model.requestInfo(admin, selected, clean);
            return Result.ok("Additional information requested from " + selected.author.name + ". Report status: Returned.");
        } catch (RuntimeException ex) {
            return Result.fail("System error: " + ex.getMessage());
        }
    }

    String details(EventReport er) {
        return "Report ID: " + er.eReportID + " | Status: " + er.eReportStatus + "\n"
                + "Event: " + er.event.eventName + " (ID " + er.event.eventID + ", " + er.event.eventType + ", " + er.event.eventDate + ")\n"
                + "Group: " + er.event.group.groupName + " | Leader: " + er.author.name + "\n"
                + "Content: " + er.content
                + (er.feedback.isEmpty() ? "" : "\nPrevious admin notes: " + er.feedback);
    }
}
