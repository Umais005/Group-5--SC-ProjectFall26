package model;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import model.Events.Event;
import model.Groups.Group;
import model.Support.Status;
import model.Users.GroupLeader;
import model.Users.GroupMember;
import model.Users.TeamMember;

/** Reports: event / member reports and team applications. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class Reports {
    // ============================================================================
    // REPORTS (inheritance)
    // ============================================================================
    public static abstract class Report {
        public abstract Integer getID();
        public abstract LocalDate getDate();
        public abstract String getStatus();
        public abstract String getContent();
    }


    public static class EventReport extends Report {
        public Integer eReportID;
        public LocalDate eReportDate;
        public String eReportStatus;
        public Event event;                        // association
        public GroupLeader author;                 // association
        public String content = "";
        public String feedback = "";

        public EventReport(Integer eReportID, LocalDate eReportDate, String eReportStatus,
                    Event event, GroupLeader author, String content) {
            this.eReportID = eReportID;
            this.eReportDate = eReportDate;
            this.eReportStatus = eReportStatus;
            this.event = event;
            this.author = author;
            this.content = content;
        }

        public boolean isReviewable() { return Status.SUBMITTED.equals(eReportStatus); }

        /** Leader answers a 'Returned' report with a new text. */
        public void resubmit(String newContent) {
            content = newContent;
            eReportDate = LocalDate.now();
            eReportStatus = Status.SUBMITTED;
        }

        /** Admin approves: the event becomes Validated and the leader is told. */
        public void validate(String notes) {
            eReportStatus = Status.VALIDATED;
            feedback = notes;
            event.changeStatus(Status.VALIDATED);
            author.receive("Your event report for '" + event.eventName + "' was validated. Admin notes: " + notes);
        }

        /** Admin asks for more information: status Returned and the leader is told. */
        public void returnForInfo(String notes) {
            eReportStatus = Status.RETURNED;
            feedback = notes;
            author.receive("Additional information requested for '" + event.eventName + "': " + notes);
        }

        @Override public Integer getID() { return eReportID; }
        @Override public LocalDate getDate() { return eReportDate; }
        @Override public String getStatus() { return eReportStatus; }
        @Override public String getContent() { return content; }
    }


    public static class MemberReport extends Report {
        public Integer mReportID;
        public LocalDate mReportDate;
        public String mReportType, mReportStatus;
        public TeamMember author;                  // association
        public Event event;                        // association
        public String content, attachmentName, feedback = "";
        public final List<String> additions = new ArrayList<>();       // extra information uploaded later

        public MemberReport(Integer mReportID, LocalDate mReportDate, String mReportType, String mReportStatus,
                     Event event, TeamMember author, String content, String attachmentName) {
            this.mReportID = mReportID;
            this.mReportDate = mReportDate;
            this.mReportType = mReportType;
            this.mReportStatus = mReportStatus;
            this.event = event;
            this.author = author;
            this.content = content;
            this.attachmentName = attachmentName;
        }

        /** Alternative flow: more information for a report that was already submitted. */
        public void append(String info, String fileName) {
            additions.add(info + " [" + fileName + "]");
            mReportStatus = Status.SUBMITTED;
        }

        public void markReviewed(String feedback) {
            mReportStatus = Status.REVIEWED;
            this.feedback = feedback == null ? "" : feedback;
            author.receive("Your report for '" + event.eventName + "' was reviewed and approved."
                    + (this.feedback.isEmpty() ? "" : " Leader notes: " + this.feedback));
        }

        public void returnForInfo(String feedback) {
            mReportStatus = Status.RETURNED;
            this.feedback = feedback;
            author.receive("Additional information requested for your report on '" + event.eventName + "': " + feedback);
        }

        public boolean isReviewable() { return Status.SUBMITTED.equals(mReportStatus); }

        @Override public Integer getID() { return mReportID; }
        @Override public LocalDate getDate() { return mReportDate; }
        @Override public String getStatus() { return mReportStatus; }
        @Override public String getContent() { return content; }
    }


    public static class TeamApplication {
        public Integer applicationID;
        public GroupMember applicant;
        public Group group;
        public String teamName, status = "Interview scheduled";
        public LocalDate interviewDate;

        public TeamApplication(Integer applicationID, GroupMember applicant, Group group, String teamName, LocalDate interviewDate) {
            this.applicationID = applicationID;
            this.applicant = applicant;
            this.group = group;
            this.teamName = teamName;
            this.interviewDate = interviewDate;
        }
    }

}
