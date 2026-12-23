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
import model.Events.EventBuilder;
import model.Events.EventObserver;
import model.Groups.Area;
import model.Groups.Group;
import model.Reports.EventReport;
import model.Reports.MemberReport;
import model.Support.IdSequence;
import model.Support.Security;
import model.Support.Status;

/** Users: users and roles. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class Users {
    // ============================================================================
    // USER HIERARCHY (inheritance)
    // ============================================================================
    public static class User {
        public Integer userID;
        public String name, phoneNo, role;
        public Area area;                                              // neighbourhood the user joined
        private String email, salt, passwordHash;
        private List<String> inbox = new ArrayList<>();         // alerts and notifications

        public User(Integer userID, String name, String email, String phoneNo, String role, String password, Area area) {
            this.userID = userID;
            this.name = name;
            this.email = email == null ? "" : email;
            this.phoneNo = phoneNo == null ? "" : phoneNo;
            this.role = role;
            this.area = area;
            this.salt = Security.newSalt();
            this.passwordHash = Security.hash(salt, password);
        }

        /** Promotion constructor: the same person with a new role (keeps id, credentials and inbox). */
        protected User(User from, String newRole) {
            this.userID = from.userID;
            this.name = from.name;
            this.email = from.email;
            this.phoneNo = from.phoneNo;
            this.role = newRole;
            this.area = from.area;
            this.salt = from.salt;
            this.passwordHash = from.passwordHash;
            this.inbox = from.inbox;
        }

        public String getEmail() { return email; }
        public boolean hasEmail() { return email != null && !email.trim().isEmpty(); }
        public boolean checkPassword(String password) {
            return password != null && Security.hash(salt, password).equals(passwordHash);
        }
        public void updateContact(String email, String phoneNo) {
            this.email = email == null ? "" : email;
            this.phoneNo = phoneNo == null ? "" : phoneNo;
        }
        public void receive(String message) {
            inbox.add(message);
            DBFacade.recordNotification(this, message);         // DATABASE CONNECTION CODE: alert is stored in the notifications table   // DEFINED IN: model/DBFacade.java -> DBFacade.recordNotification()
        }

        // DATABASE CONNECTION CODE: used when users are loaded from / saved to the users table
        public String getSalt() { return salt; }
        public String getPasswordHash() { return passwordHash; }
        public void restoreCredentials(String salt, String passwordHash) { this.salt = salt; this.passwordHash = passwordHash; }
        public void restoreInbox(String message) { inbox.add(message); }
        public List<String> getInbox() { return Collections.unmodifiableList(inbox); }
        public void clearInbox() { inbox.clear(); }

        @Override
        public String toString() { return name + " (" + role + ")"; }
    }


    /** Group Member: belongs to at most one Group and observes the events of that group. */
    public static class GroupMember extends User implements EventObserver {
        public Group group;                                            // the ACTIVE group (selected in the My Groups tab)
        public final java.util.List<Group> groups = new java.util.ArrayList<>();   // all joined groups (same area), 1..*

        public GroupMember(Integer userID, String name, String email, String phoneNo, String password, Area area) {
            super(userID, name, email, phoneNo, Status.R_MEMBER, password, area);
        }

        public GroupMember(User from) {
            super(from, Status.R_MEMBER);
        }

        protected GroupMember(Integer userID, String name, String email, String phoneNo, String role, String password, Area area) {
            super(userID, name, email, phoneNo, role, password, area);
        }

        public boolean isInGroup(Group g) {
            if (g == null) return false;
            for (Group x : groups) if (x.groupID.equals(g.groupID)) return true;
            return group != null && group.groupID.equals(g.groupID);
        }
        public void joinGroup(Group g) { g.addMember(this); }

        @Override
        public void update(Event event, String message) {
            receive("[" + event.eventName + "] " + message);
        }
    }


    public static class TeamMember extends GroupMember {
        public String teamName;
        public final List<MemberReport> reports = new ArrayList<>();   // association: team member -> member reports

        public TeamMember(Integer userID, String name, String email, String phoneNo, String password, Area area, String teamName) {
            super(userID, name, email, phoneNo, Status.R_TEAM, password, area);
            this.teamName = teamName;
        }

        protected TeamMember(Integer userID, String name, String email, String phoneNo, String role,
                             String password, Area area, String teamName) {
            super(userID, name, email, phoneNo, role, password, area);
            this.teamName = teamName;
        }

        public MemberReport submitMemberReport(MemberReport report) {
            report.author = this;
            reports.add(report);
            return report;
        }
    }


    public static class GroupLeader extends TeamMember {
        public GroupLeader(Integer userID, String name, String email, String phoneNo, String password, Area area) {
            super(userID, name, email, phoneNo, Status.R_LEADER, password, area, "Leadership");
        }

        /** UC establish framework: builds the event with the Builder and adds it to the group. */
        public Event establishFramework(EventBuilder builder) {
            assert group != null : "Leader must belong to an established group";
            Event e = builder.group(group).leader(this).build();
            group.addEvent(e);
            return e;
        }

        /** Leader submits the report of a held event (input of the validation use case); a returned report is re-submitted. */
        public EventReport submitEventReport(Event event, String content) {
            if (event.report != null) {
                event.report.resubmit(content);
                return event.report;
            }
            EventReport r = new EventReport(IdSequence.nextReportID(), LocalDate.now(), Status.SUBMITTED, event, this, content);
            event.report = r;
            return r;
        }

        /** Leader edits the name and description of the group (name must stay unique in the area). */
        public void editGroupDetails(String newName, String newDescription) {
            assert group != null : "Leader must belong to a group";
            group.groupName = newName;
            group.description = newDescription;
        }

        /** Leader reviews a team member's report. */
        public void reviewMemberReport(MemberReport report, boolean approve, String feedback) {
            if (approve) report.markReviewed(feedback);
            else report.returnForInfo(feedback);
        }
    }


    public static class SiteAdmin extends User {
        public SiteAdmin(Integer userID, String name, String email, String phoneNo, String password) {
            super(userID, name, email, phoneNo, Status.R_ADMIN, password, null);
        }

        public void validateEventReport(EventReport report, String notes) { report.validate(notes); }
        public void requestAdditionalInfo(EventReport report, String notes) { report.returnForInfo(notes); }

        /** Decides a group establishment or unlock request; returns the new group for an approved establishment. */
        public Group decide(Request request, boolean approve, String note) { return request.decide(approve, note); }
    }

}
