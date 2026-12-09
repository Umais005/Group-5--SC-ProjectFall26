import java.util.List;

/** Review Team Member Report: only Submitted reports can be decided; a request for info needs feedback. */
class ReviewTeamMemberReportController {
    private final ReviewTeamMemberReportModel model = new ReviewTeamMemberReportModel();

    boolean allowed() { return Access.activeLeader(Session.current); }

    String blockedMessage() { return "Only a Group Leader with an active group can review team member reports."; }

    GroupLeader me() { return (GroupLeader) Session.current; }

    List<MemberReport> reports() { return allowed() ? model.reports(me()) : new java.util.ArrayList<>(); }

    String details(MemberReport r) {
        StringBuilder sb = new StringBuilder();
        sb.append("Report #").append(r.mReportID).append(" | ").append(r.mReportType).append(" | Status: ").append(r.mReportStatus).append("\n")
          .append("Event: ").append(r.event.eventName).append(" (").append(r.event.eventDate).append(")\n")
          .append("Author: ").append(r.author.name).append(" | Attachment: ").append(r.attachmentName).append("\n")
          .append("Summary: ").append(r.content);
        for (String a : r.additions) sb.append("\nAddition: ").append(a);
        if (!r.feedback.isEmpty()) sb.append("\nEarlier feedback: ").append(r.feedback);
        return sb.toString();
    }

    String check(MemberReport r, boolean approve, String feedback) {
        if (!allowed()) return blockedMessage();
        if (r == null) return "Select a report from the list.";
        if (!r.isReviewable()) return "This report is '" + r.mReportStatus + "' - nothing to review.";
        String f = Rules.cleanText(feedback);
        if (!approve && f.length() < 10) return "Next: say what information is missing (10-300 characters).";
        return null;
    }

    Result submit(MemberReport r, boolean approve, String feedback) {
        String problem = check(r, approve, feedback);
        if (problem != null) return Result.fail(problem);
        try {
            model.review(me(), r, approve, Rules.cleanText(feedback));
            return Result.ok(approve ? "Report #" + r.mReportID + " approved. " + r.author.name + " was notified."
                    : "Additional information requested from " + r.author.name + ".");
        } catch (RuntimeException ex) {
            return Result.fail("Review failed: " + ex.getMessage());
        }
    }
}
