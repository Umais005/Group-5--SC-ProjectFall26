import java.util.List;

/** Submit member report: domain access. */
class SubmitMemberReportModel {
    List<Event> events(TeamMember m) { return Session.facade.getReportableEvents(m); }

    MemberReport existing(Event e, TeamMember m) { return Session.facade.findMemberReport(e, m); }

    MemberReport submit(TeamMember m, Event e, String text, String file, boolean addendum) {
        return Session.facade.submitMemberReport(m, e, text, file, addendum);
    }
}
