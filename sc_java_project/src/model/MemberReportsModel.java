package model;

import java.util.List;
import model.Events.Event;
import model.Reports.MemberReport;
import model.Support.Session;
import model.Users.GroupLeader;
import model.Users.TeamMember;

/** MemberReportsModel: the functions of one screen, one nested class each. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class MemberReportsModel {
    /** Submit member report: domain access. */
    public static class SubmitMemberReportModel {
        // CALLED FROM: controller/MemberReportsController.java -> SubmitMemberReportController.events()
        public List<Event> events(TeamMember m) { return Session.facade.getReportableEvents(m); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getReportableEvents()
        // CALLED FROM: controller/MemberReportsController.java -> SubmitMemberReportController.isAddendum(); controller/MemberReportsController.java -> SubmitMemberReportController.reportStatus()
        public MemberReport existing(Event e, TeamMember m) { return Session.facade.findMemberReport(e, m); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.findMemberReport()
        // CALLED FROM: controller/MemberReportsController.java -> SubmitMemberReportController.submit()
        public MemberReport submit(TeamMember m, Event e, String text, String file, boolean addendum) {
            return Session.facade.submitMemberReport(m, e, text, file, addendum);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.submitMemberReport()
        }
    }


    /** Review Team Member Report: domain access. */
    public static class ReviewMemberReportsModel {
        // CALLED FROM: controller/MemberReportsController.java -> ReviewMemberReportsController.reports()
        public List<MemberReport> reports(GroupLeader l) { return Session.facade.getMemberReportsForLeader(l); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getMemberReportsForLeader()
        // CALLED FROM: controller/MemberReportsController.java -> ReviewMemberReportsController.submit()
        public void review(GroupLeader l, MemberReport r, boolean approve, String feedback) { Session.facade.reviewMemberReport(l, r, approve, feedback); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.reviewMemberReport()
    }

}
