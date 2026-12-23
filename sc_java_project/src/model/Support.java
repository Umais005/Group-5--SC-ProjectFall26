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
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import model.Users.GroupLeader;
import model.Users.GroupMember;
import model.Users.SiteAdmin;
import model.Users.TeamMember;
import model.Users.User;

/** Support: status constants, id sequences, hashing, the session and access rules. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class Support {
    // ============================================================================
    // CONSTANTS, ID GENERATION, SECURITY, SESSION, ACCESS RULES
    // ============================================================================
    public static final class Status {
        public static final String ACTIVE = "Active", LOCKED = "Locked", RETIRED = "Retired";
        public static final String FRAMEWORK = "Framework", SCHEDULED = "Scheduled", HELD = "Held", VALIDATED = "Validated", CANCELLED = "Cancelled";
        public static final String REQ_ESTABLISH = "Establishment", REQ_UNLOCK = "Unlock";
        public static final String SUBMITTED = "Submitted", REVIEWED = "Reviewed", RETURNED = "Returned";
        public static final String APPROVED = "Approved", REJECTED = "Rejected";
        public static final String PAID = "Paid", PENDING = "Pending", FAILED = "Failed", REFUNDED = "Refunded";
        public static final String CARD = "Card", CASH = "Cash on arrival";
        public static final String R_USER = "User", R_MEMBER = "Group Member", R_TEAM = "Team Member",
                R_LEADER = "Group Leader", R_ADMIN = "Site Admin";
        public static final String PHOTO = "Photo", VIDEO = "Video";
        public static final String[] EVENT_TYPES = {"Tree Plantation", "Cleanup Drive", "Recycling Drive", "Awareness Walk", "Park Restoration"};
        public static final String[] TEAM_NAMES = {"Plantation & Logistics Team", "Media & Documentation Team", "Community Outreach Team"};
        private Status() { }
    }


    public static final class IdSequence {
        private static int user = 210100, event = 500130, item = 9000, payment = 8000, registration = 4500,
                eventReport = 7000, memberReport = 9100, request = 6000, media = 7700, certificate = 3000,
                application = 5500, group = 30500;
        public static Integer nextUserID() { return user++; }
        public static Integer nextEventID() { return event++; }
        public static Integer nextItemID() { return item++; }
        public static Integer nextPaymentID() { return payment++; }
        public static String nextRegistrationNo() { return "REG-" + String.format("%06d", registration++); }
        public static Integer nextReportID() { return eventReport++; }
        public static Integer nextMReportID() { return memberReport++; }
        public static Integer nextRequestID() { return request++; }
        public static Integer nextMediaID() { return media++; }
        public static Integer nextCertificateID() { return certificate++; }
        public static Integer nextApplicationID() { return application++; }
        public static Integer nextGroupID() { return group++; }
        // DATABASE CONNECTION CODE: registration numbers are strings (PK), so continue after the highest one stored in the database
        public static void continueRegistrationAfter(int highest) { registration = Math.max(registration, highest + 1); }
        private IdSequence() { }
    }


    /** Passwords are stored as a salted SHA-256 hash (SRS security requirement). */
    public static final class Security {
        private static final SecureRandom RANDOM = new SecureRandom();
        public static String newSalt() {
            byte[] b = new byte[16];
            RANDOM.nextBytes(b);
            return toHex(b);
        }
        public static String hash(String salt, String password) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                return toHex(md.digest((salt + password).getBytes(StandardCharsets.UTF_8)));
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("SHA-256 unavailable", e);
            }
        }
        private static String toHex(byte[] bytes) {
            StringBuilder sb = new StringBuilder();
            for (byte x : bytes) sb.append(String.format("%02x", x));
            return sb.toString();
        }
        private Security() { }
    }


    /** Holds the logged-in user and the single facade shared by all screens. */
    public static final class Session {
        public static User current;
        // DATABASE CONNECTION CODE: the facade is created by connect() once the database is reachable
        public static EcoDriveFacade facade;
        public static void connect() { facade = new EcoDriveFacade(new DBFacade()); }
        private Session() { }
    }


    /** Role based access rules (pre-conditions of the use cases). */
    public static final class Access {
        /** A Group Member / Team Member (not the leader): may belong to several groups of the same area. */
        public static boolean joinedMember(User u) { return u instanceof GroupMember && !(u instanceof GroupLeader); }
        /** Users who may join a group: users without a group, and members who want another group of their area. */
        public static boolean canJoin(User u) { return plainUser(u) || joinedMember(u); }
        public static boolean inGroup(User u) { return u instanceof GroupMember && ((GroupMember) u).group != null; }
        public static boolean activeLeader(User u) { return u instanceof GroupLeader && inGroup(u) && ((GroupLeader) u).group.isActive(); }
        public static boolean teamMember(User u) { return u instanceof TeamMember && inGroup(u); }
        public static boolean admin(User u) { return u instanceof SiteAdmin; }
        public static boolean plainUser(User u) { return u != null && !(u instanceof GroupMember) && !(u instanceof SiteAdmin); }
        public static boolean leaderWithoutGroup(User u) { return u instanceof GroupLeader && ((GroupLeader) u).group == null; }
        /** Leader of a group that is Active or Locked (a retired group no longer has members or a leader). */
        public static boolean leaderWithGroup(User u) { return u instanceof GroupLeader && inGroup(u); }
        public static boolean lockedLeader(User u) { return leaderWithGroup(u) && ((GroupLeader) u).group.isLocked(); }
        public static boolean leader(User u) { return u instanceof GroupLeader; }
        /** A Team Member who is not the leader (leaders review reports, they do not write them). */
        /** Plain Group Member: the only role that registers (leaders and team members take part in every event of their group). */
        public static boolean plainMember(User u) { return inGroup(u) && !(u instanceof TeamMember); }
        public static boolean reportingMember(User u) { return teamMember(u) && !(u instanceof GroupLeader); }
        public static boolean loggedIn(User u) { return u != null; }
        private Access() { }
    }


    // ============================================================================
    // DATABASE CONNECTION CODE
    // FACADE PATTERN 1 - DBFacade: the only class that talks to MySQL (through DatabaseConnection).
    // It keeps the loaded objects in lists for fast reading, and every change is written to the database.
    // ============================================================================
    public static class DatabaseException extends RuntimeException {
        public DatabaseException(String message, Throwable cause) { super(message, cause); }
    }

}
