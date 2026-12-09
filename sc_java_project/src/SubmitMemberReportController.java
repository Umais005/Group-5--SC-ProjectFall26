import java.io.File;
import java.util.List;

/** Submit member report: validation of the summary and the attachment (type and size). */
class SubmitMemberReportController {
    static final long MAX_BYTES = 10L * 1024 * 1024;
    static final String[] EXTENSIONS = {"pdf", "docx", "txt"};
    private final SubmitMemberReportModel model = new SubmitMemberReportModel();

    SubmitMemberReportModel model() { return model; }

    boolean allowed() { return Access.teamMember(Session.current); }

    String blockedMessage() { return "Only a Team Member of a group can submit member reports."; }

    TeamMember me() { return (TeamMember) Session.current; }

    List<Event> events() { return model.events(me()); }

    /** True when the member already reported on this event, so the screen switches to 'add more information'. */
    boolean isAddendum(Event e) { return e != null && model.existing(e, me()) != null; }

    String reportStatus(Event e) {
        MemberReport r = e == null ? null : model.existing(e, me());
        return r == null ? "No report yet - this will be a new report" : "Existing report #" + r.mReportID + " (" + r.mReportStatus + ") - you can add information";
    }

    String fileProblem(File f) {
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

    String check(Event e, String summary, File file) {
        if (!allowed()) return blockedMessage();
        if (e == null) return "Next: select the event.";
        if (!Status.HELD.equals(e.eventStatus)) return "Reports can only be submitted for held events.";
        if (Rules.cleanText(summary).length() < 20) return "Next: write the report summary (20-1000 characters).";
        return fileProblem(file);
    }

    Result submit(Event e, String summary, File file) {
        String problem = check(e, summary, file);
        if (problem != null) return Result.fail(problem);
        try {
            boolean addendum = isAddendum(e);
            MemberReport r = model.submit(me(), e, Rules.cleanText(summary), file.getName(), addendum);
            return Result.ok((addendum ? "Additional information added to report #" : "Report #") + r.mReportID
                    + " saved with status '" + r.mReportStatus + "'. Your Group Leader has been notified.");
        } catch (RuntimeException ex) {
            return Result.fail("Could not submit the report: " + ex.getMessage());
        }
    }
}
