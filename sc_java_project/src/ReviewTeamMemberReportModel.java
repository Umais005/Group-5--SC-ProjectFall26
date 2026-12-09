import java.util.List;

/** Review Team Member Report: domain access. */
class ReviewTeamMemberReportModel {
    List<MemberReport> reports(GroupLeader l) { return Session.facade.getMemberReportsForLeader(l); }

    void review(GroupLeader l, MemberReport r, boolean approve, String feedback) { Session.facade.reviewMemberReport(l, r, approve, feedback); }
}
