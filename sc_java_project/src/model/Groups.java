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
import model.Reports.TeamApplication;
import model.Support.Status;
import model.Users.GroupLeader;
import model.Users.GroupMember;

/** Groups: groups, areas and leaderboard. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class Groups {
    // ============================================================================
    // GROUP AND AREA (aggregation)
    // ============================================================================
    public static class Group {
        public Integer groupID, groupRank;
        public String groupName, groupStatus, description = "";
        // life cycle: Active -> Locked (admin) -> Active (unlock request) ; Active/Locked -> Retired (leader)
        public LocalDate createdDate = LocalDate.now(), lockedDate, retiredDate;
        public String lockReason = "", retireReason = "";
        public int membersAtRetirement;
        public Area area;                                              // association: group -> area
        public GroupLeader leader;                                     // association: group -> leader
        public final List<GroupMember> members = new ArrayList<>();    // aggregation: group o-- members
        public final List<Event> events = new ArrayList<>();           // aggregation: group o-- events

        public Group(Integer groupID, String groupName, String groupStatus, Integer groupRank) {
            this.groupID = groupID;
            this.groupName = groupName;
            this.groupStatus = groupStatus;
            this.groupRank = groupRank;
        }

        public boolean isActive() { return Status.ACTIVE.equals(groupStatus); }
        public boolean isLocked() { return Status.LOCKED.equals(groupStatus); }
        public boolean isRetired() { return Status.RETIRED.equals(groupStatus); }

        /** Last day anything happened: the newest non-cancelled event, or the day the group was established. */
        public LocalDate lastActivityDate() {
            LocalDate last = createdDate == null ? LocalDate.now() : createdDate;
            for (Event e : events) {
                if (!Status.CANCELLED.equals(e.eventStatus) && e.eventDate.isAfter(last)) last = e.eventDate;
            }
            return last;
        }

        public boolean hasUpcomingEvent() {
            for (Event e : events) if (e.isCurrent()) return true;
            return false;
        }

        /** Inactive = Active group, nothing planned, and the last activity is older than the given number of days. */
        public boolean isInactiveFor(int days) {
            return isActive() && !hasUpcomingEvent() && lastActivityDate().isBefore(LocalDate.now().minusDays(days));
        }

        /** Admin locks an inactive group: nobody can create events or register, the group can ask for an unlock. */
        public void lock(String reason) {
            groupStatus = Status.LOCKED;
            lockedDate = LocalDate.now();
            lockReason = reason;
            for (GroupMember m : members) m.receive("Group '" + groupName + "' was locked: " + reason);
        }

        /** Approved unlock request. */
        public void unlock() {
            groupStatus = Status.ACTIVE;
            lockedDate = null;
            lockReason = "";
            for (GroupMember m : members) m.receive("Group '" + groupName + "' is active again.");
        }

        /** Leader retires the group: upcoming events are cancelled by the facade, members are released. */
        public void retire(String reason) {
            membersAtRetirement = members.size();
            groupStatus = Status.RETIRED;
            retiredDate = LocalDate.now();
            retireReason = reason;
        }

        public int getMemberCountForDisplay() { return isRetired() ? membersAtRetirement : members.size(); }

        /** Adding a member also subscribes it (Observer) to every event of the group. */
        public void addMember(GroupMember m) {
            if (!members.contains(m)) {
                members.add(m);
                if (!m.groups.contains(this)) m.groups.add(this);
                if (m.group == null) m.group = this;   // the first group joined becomes the active one
                for (Event e : events) e.attach(m);
            }
        }

        public void removeMember(GroupMember m) {
            members.remove(m);
            m.groups.remove(this);
            if (m.group == this) m.group = m.groups.isEmpty() ? null : m.groups.get(0);
            for (Event e : events) e.detach(m);
        }

        /** Adding an event subscribes all current members and alerts them. */
        public void addEvent(Event e) {
            events.add(e);
            e.group = this;
            for (GroupMember m : members) e.attach(m);
            e.notifyObservers("New event framework established for " + e.eventDate + " at " + e.venue + ".");
        }

        public int getValidatedEventCount(String eventType) {
            int n = 0;
            for (Event e : events) {
                if (Status.VALIDATED.equals(e.eventStatus) && (eventType == null || eventType.equals(e.eventType))) n++;
            }
            return n;
        }

        public int getScore(String eventType) { return getValidatedEventCount(eventType) * 50 + getMemberCountForDisplay() * 5; }
        public int getScore() { return getScore(null); }

        @Override
        public String toString() { return groupID + " - " + groupName; }
    }


    public static class Area {
        public Integer areaID;
        public String areaName, areaLocation;
        public final List<Group> groups = new ArrayList<>();           // aggregation: area o-- groups

        public Area(Integer areaID, String areaName, String areaLocation) {
            this.areaID = areaID;
            this.areaName = areaName;
            this.areaLocation = areaLocation;
        }

        public void addGroup(Group g) {
            groups.add(g);
            g.area = this;
        }

        public List<Group> activeGroups() {
            List<Group> result = new ArrayList<>();
            for (Group g : groups) if (g.isActive()) result.add(g);
            return result;
        }

        @Override
        public String toString() { return areaName; }
    }


    public static class LeaderboardEntry {
        public final int rank;
        public final Group group;
        public final int validatedEvents, score;
        public LeaderboardEntry(int rank, Group group, int validatedEvents, int score) {
            this.rank = rank;
            this.group = group;
            this.validatedEvents = validatedEvents;
            this.score = score;
        }
    }


    public static class JoinResult {
        public final GroupMember member;
        public final TeamApplication application;      // null when joined as plain Group Member
        public final String sentVia;
        public JoinResult(GroupMember member, TeamApplication application, String sentVia) {
            this.member = member;
            this.application = application;
            this.sentVia = sentVia;
        }
    }

}
