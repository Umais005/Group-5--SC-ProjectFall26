package controller;

import java.io.File;
import java.util.List;
import model.Events.Event;
import model.MemberReportsModel.ReviewMemberReportsModel;
import model.MemberReportsModel.SubmitMemberReportModel;
import model.Reports.MemberReport;
import model.Result;
import model.Rules;
import model.Support.Access;
import model.Support.Session;
import model.Support.Status;
import model.Users.GroupLeader;
import model.Users.TeamMember;

/** MemberReportsController: the functions of one screen, one nested class each. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class MemberReportsController {
    /** Submit member report: validation of the summary and the attachment (type and size). */
    public static class SubmitMemberReportController {
        public static final long MAX_BYTES = 10L * 1024 * 1024;
        public static final String[] EXTENSIONS = {"pdf", "docx", "txt"};
        private final SubmitMemberReportModel model = new SubmitMemberReportModel();

        public SubmitMemberReportModel model() { return model; }
        // CALLED FROM: view/SubmitMemberReportView.java -> SubmitMemberReportView constructor
        public boolean allowed() { return Access.reportingMember(Session.current); }
        // CALLED FROM: view/SubmitMemberReportView.java -> SubmitMemberReportView constructor
        public String blockedMessage() { return "Only a Team Member of a group can submit member reports."; }

        public TeamMember me() { return (TeamMember) Session.current; }
        // CALLED FROM: view/SubmitMemberReportView.java -> SubmitMemberReportView constructor
        public List<Event> events() { return model.events(me()); }   // DEFINED IN: model/MemberReportsModel.java -> SubmitMemberReportModel.events()

        /** True when the member already reported on this event, so the screen switches to 'add more information'. */
        public boolean isAddendum(Event e) { return e != null && model.existing(e, me()) != null; }   // DEFINED IN: model/MemberReportsModel.java -> SubmitMemberReportModel.existing()
        // CALLED FROM: view/SubmitMemberReportView.java -> SubmitMemberReportView constructor
        public String reportStatus(Event e) {
            MemberReport r = e == null ? null : model.existing(e, me());   // DEFINED IN: model/MemberReportsModel.java -> SubmitMemberReportModel.existing()
            return r == null ? "No report yet - this will be a new report" : "Existing report #" + r.mReportID + " (" + r.mReportStatus + ") - you can add information";
        }
        // CALLED FROM: view/SubmitMemberReportView.java -> SubmitMemberReportView constructor
        public String fileProblem(File f) {
            if (f == null) return "Next: attach a file (PDF, DOCX or TXT, max 10 MB).";
            String n = f.getName().toLowerCase();
            boolean okExt = false;
            for (String x : EXTENSIONS) if (n.endsWith("." + x)) okExt = true;
            if (!okExt) return "Only PDF, DOCX or TXT files are accepted.";
            if (!f.isFile() || !f.canRead()) return "The selected file cannot be read.";
            if (f.length() == 0) return "The selected file is empty.";
            if (f.length() > MAX_BYTES) return "The file is larger than 10 MB.";
            return null;
        }
        // CALLED FROM: view/SubmitMemberReportView.java -> SubmitMemberReportView constructor
        public String check(Event e, String summary, File file) {
            if (!allowed()) return blockedMessage();
            if (e == null) return "Next: select the event.";
            if (!Status.HELD.equals(e.eventStatus)) return "Reports can only be submitted for held events.";
            if (Rules.cleanText(summary).length() < 20) return "Next: write the report summary (20-1000 characters).";
            return fileProblem(file);
        }
        // CALLED FROM: view/SubmitMemberReportView.java -> SubmitMemberReportView constructor
        public Result submit(Event e, String summary, File file) {
            String problem = check(e, summary, file);
            if (problem != null) return Result.fail(problem);
            try {
                boolean addendum = isAddendum(e);
                MemberReport r = model.submit(me(), e, Rules.cleanText(summary), file.getName(), addendum);   // DEFINED IN: model/MemberReportsModel.java -> SubmitMemberReportModel.submit()
                return Result.ok((addendum ? "Additional information added to report #" : "Report #") + r.mReportID
                        + " saved with status '" + r.mReportStatus + "'. Your Group Leader has been notified.");
            } catch (RuntimeException ex) {
                return Result.fail("Could not submit the report: " + ex.getMessage());
            }
        }
    }


    /** Review Team Member Report: only Submitted reports can be decided; a request for info needs feedback. */
    public static class ReviewMemberReportsController {
        private final ReviewMemberReportsModel model = new ReviewMemberReportsModel();
        // CALLED FROM: view/ReviewMemberReportsView.java -> ReviewMemberReportsView constructor
        public boolean allowed() { return Access.activeLeader(Session.current); }

        public String blockedMessage() { return "Only a Group Leader with an active group can review team member reports."; }

        public GroupLeader me() { return (GroupLeader) Session.current; }
        // CALLED FROM: view/ReviewMemberReportsView.java -> ReviewMemberReportsView constructor
        public List<MemberReport> reports() { return allowed() ? model.reports(me()) : new java.util.ArrayList<>(); }   // DEFINED IN: model/MemberReportsModel.java -> ReviewMemberReportsModel.reports()
        // CALLED FROM: view/ReviewMemberReportsView.java -> ReviewMemberReportsView constructor
        public String details(MemberReport r) {
            StringBuilder sb = new StringBuilder();
            sb.append("Report #").append(r.mReportID).append(" | ").append(r.mReportType).append(" | Status: ").append(r.mReportStatus).append("\n")
              .append("Event: ").append(r.event.eventName).append(" (").append(r.event.eventDate).append(")\n")
              .append("Author: ").append(r.author.name).append(" | Attachment: ").append(r.attachmentName).append("\n")
              .append("Summary: ").append(r.content);
            for (String a : r.additions) sb.append("\nAddition: ").append(a);
            if (!r.feedback.isEmpty()) sb.append("\nEarlier feedback: ").append(r.feedback);
            return sb.toString();
        }
        // CALLED FROM: view/ReviewMemberReportsView.java -> ReviewMemberReportsView constructor
        public String check(MemberReport r, boolean approve, String feedback) {
            if (!allowed()) return blockedMessage();
            if (r == null) return "Select a report from the list.";
            if (!r.isReviewable()) return "This report is '" + r.mReportStatus + "' - nothing to review.";
            String f = Rules.cleanText(feedback);
            if (!approve && f.length() < 10) return "Next: say what information is missing (10-300 characters).";
            return null;
        }
        // CALLED FROM: view/ReviewMemberReportsView.java -> ReviewMemberReportsView constructor
        public Result submit(MemberReport r, boolean approve, String feedback) {
            String problem = check(r, approve, feedback);
            if (problem != null) return Result.fail(problem);
            try {
                model.review(me(), r, approve, Rules.cleanText(feedback));   // DEFINED IN: model/MemberReportsModel.java -> ReviewMemberReportsModel.review()
                return Result.ok(approve ? "Report #" + r.mReportID + " approved. " + r.author.name + " was notified."
                        : "Additional information requested from " + r.author.name + ".");
            } catch (RuntimeException ex) {
                return Result.fail("Review failed: " + ex.getMessage());
            }
        }
    }

}
