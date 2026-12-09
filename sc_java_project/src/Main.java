import javax.swing.SwingUtilities;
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

/*
 * ECO-DRIVE PLATFORM - domain layer (Main.java) covering all use cases
 *
 * RELATIONS
 *   Inheritance : User <- GroupMember <- TeamMember <- GroupLeader ; User <- SiteAdmin
 *                 Report <- MemberReport, EventReport
 *   Aggregation : Area o-- Group ;  Group o-- GroupMember ;  Group o-- Event
 *   Composition : Event *-- EventItem, Schedule, Media, Registration ;  Registration *-- Payment
 *   Association : Event -> Group / Area / GroupLeader ; Registration -> GroupMember, Event ;
 *                 MemberReport -> TeamMember, Event ; EventReport -> Event, GroupLeader ;
 *                 Request -> GroupLeader, Area ; TeamApplication -> GroupMember, Group ;
 *                 Certificate -> GroupMember, Event ; Media -> User (uploader), Event
 *
 * PATTERNS
 *   Observer : Event (subject) notifies GroupMember (observer) about frameworks, schedules and status changes
 *   Builder  : EventBuilder builds an Event step by step
 *   Adapter  : PaymentGatewayAdapter / NotificationAdapter wrap third-party services
 *   Facade   : DBFacade (data access) and EcoDriveFacade (single entry point used by every controller/model)
 */

// ============================================================================
// CONSTANTS, ID GENERATION, SECURITY, SESSION, ACCESS RULES
// ============================================================================
final class Status {
    static final String ACTIVE = "Active", LOCKED = "Locked", RETIRED = "Retired";
    static final String FRAMEWORK = "Framework", SCHEDULED = "Scheduled", HELD = "Held", VALIDATED = "Validated";
    static final String SUBMITTED = "Submitted", REVIEWED = "Reviewed", RETURNED = "Returned";
    static final String APPROVED = "Approved", REJECTED = "Rejected";
    static final String PAID = "Paid", PENDING = "Pending", FAILED = "Failed";
    static final String CARD = "Card", CASH = "Cash on arrival";
    static final String R_USER = "User", R_MEMBER = "Group Member", R_TEAM = "Team Member",
            R_LEADER = "Group Leader", R_ADMIN = "Site Admin";
    static final String PHOTO = "Photo", VIDEO = "Video";
    static final String[] EVENT_TYPES = {"Tree Plantation", "Cleanup Drive", "Recycling Drive", "Awareness Walk", "Park Restoration"};
    static final String[] TEAM_NAMES = {"Plantation & Logistics Team", "Media & Documentation Team", "Community Outreach Team"};
    private Status() { }
}

final class IdSequence {
    private static int user = 210100, event = 500130, item = 9000, payment = 8000, registration = 4500,
            eventReport = 7000, memberReport = 9100, request = 6000, media = 7700, certificate = 3000,
            application = 5500, group = 30500;
    static Integer nextUserID() { return user++; }
    static Integer nextEventID() { return event++; }
    static Integer nextItemID() { return item++; }
    static Integer nextPaymentID() { return payment++; }
    static String nextRegistrationNo() { return "REG-" + String.format("%06d", registration++); }
    static Integer nextReportID() { return eventReport++; }
    static Integer nextMReportID() { return memberReport++; }
    static Integer nextRequestID() { return request++; }
    static Integer nextMediaID() { return media++; }
    static Integer nextCertificateID() { return certificate++; }
    static Integer nextApplicationID() { return application++; }
    static Integer nextGroupID() { return group++; }
    // DATABASE CONNECTION CODE: registration numbers are strings (PK), so continue after the highest one stored in the database
    static void continueRegistrationAfter(int highest) { registration = Math.max(registration, highest + 1); }
    private IdSequence() { }
}

/** Passwords are stored as a salted SHA-256 hash (SRS security requirement). */
final class Security {
    private static final SecureRandom RANDOM = new SecureRandom();
    static String newSalt() {
        byte[] b = new byte[16];
        RANDOM.nextBytes(b);
        return toHex(b);
    }
    static String hash(String salt, String password) {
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
final class Session {
    static User current;
    // DATABASE CONNECTION CODE: the facade is created by connect() once the database is reachable
    static EcoDriveFacade facade;
    static void connect() { facade = new EcoDriveFacade(new DBFacade()); }
    private Session() { }
}

/** Role based access rules (pre-conditions of the use cases). */
final class Access {
    static boolean inGroup(User u) { return u instanceof GroupMember && ((GroupMember) u).group != null; }
    static boolean activeLeader(User u) { return u instanceof GroupLeader && inGroup(u) && ((GroupLeader) u).group.isActive(); }
    static boolean teamMember(User u) { return u instanceof TeamMember && inGroup(u); }
    static boolean admin(User u) { return u instanceof SiteAdmin; }
    static boolean plainUser(User u) { return u != null && !(u instanceof GroupMember) && !(u instanceof SiteAdmin); }
    static boolean leaderWithoutGroup(User u) { return u instanceof GroupLeader && ((GroupLeader) u).group == null; }
    private Access() { }
}

// ============================================================================
// OBSERVER PATTERN - observer interface (subject is Event)
// ============================================================================
interface EventObserver {
    void update(Event event, String message);
}

// ============================================================================
// USER HIERARCHY (inheritance)
// ============================================================================
class User {
    public Integer userID;
    public String name, phoneNo, role;
    Area area;                                              // neighbourhood the user joined
    private String email, salt, passwordHash;
    private List<String> inbox = new ArrayList<>();         // alerts and notifications

    User(Integer userID, String name, String email, String phoneNo, String role, String password, Area area) {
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
        DBFacade.recordNotification(this, message);         // DATABASE CONNECTION CODE: alert is stored in the notifications table
    }

    // DATABASE CONNECTION CODE: used when users are loaded from / saved to the users table
    public String getSalt() { return salt; }
    public String getPasswordHash() { return passwordHash; }
    void restoreCredentials(String salt, String passwordHash) { this.salt = salt; this.passwordHash = passwordHash; }
    void restoreInbox(String message) { inbox.add(message); }
    public List<String> getInbox() { return Collections.unmodifiableList(inbox); }
    public void clearInbox() { inbox.clear(); }

    @Override
    public String toString() { return name + " (" + role + ")"; }
}

/** Group Member: belongs to at most one Group and observes the events of that group. */
class GroupMember extends User implements EventObserver {
    Group group;                                            // association: member -> group (0..1)

    GroupMember(Integer userID, String name, String email, String phoneNo, String password, Area area) {
        super(userID, name, email, phoneNo, Status.R_MEMBER, password, area);
    }

    GroupMember(User from) {
        super(from, Status.R_MEMBER);
    }

    protected GroupMember(Integer userID, String name, String email, String phoneNo, String role, String password, Area area) {
        super(userID, name, email, phoneNo, role, password, area);
    }

    boolean isInGroup(Group g) { return group != null && g != null && group.groupID.equals(g.groupID); }
    void joinGroup(Group g) { g.addMember(this); }

    @Override
    public void update(Event event, String message) {
        receive("[" + event.eventName + "] " + message);
    }
}

class TeamMember extends GroupMember {
    String teamName;
    final List<MemberReport> reports = new ArrayList<>();   // association: team member -> member reports

    TeamMember(Integer userID, String name, String email, String phoneNo, String password, Area area, String teamName) {
        super(userID, name, email, phoneNo, Status.R_TEAM, password, area);
        this.teamName = teamName;
    }

    protected TeamMember(Integer userID, String name, String email, String phoneNo, String role,
                         String password, Area area, String teamName) {
        super(userID, name, email, phoneNo, role, password, area);
        this.teamName = teamName;
    }

    MemberReport submitMemberReport(MemberReport report) {
        report.author = this;
        reports.add(report);
        return report;
    }
}

class GroupLeader extends TeamMember {
    GroupLeader(Integer userID, String name, String email, String phoneNo, String password, Area area) {
        super(userID, name, email, phoneNo, Status.R_LEADER, password, area, "Leadership");
    }

    /** UC establish framework: builds the event with the Builder and adds it to the group. */
    Event establishFramework(EventBuilder builder) {
        assert group != null : "Leader must belong to an established group";
        Event e = builder.group(group).leader(this).build();
        group.addEvent(e);
        return e;
    }

    /** Leader submits the report of a held event (input of the validation use case). */
    EventReport submitEventReport(Event event, String content) {
        EventReport r = new EventReport(IdSequence.nextReportID(), LocalDate.now(), Status.SUBMITTED, event, this, content);
        event.report = r;
        return r;
    }

    /** Leader reviews a team member's report. */
    void reviewMemberReport(MemberReport report, boolean approve, String feedback) {
        if (approve) report.markReviewed(feedback);
        else report.returnForInfo(feedback);
    }
}

class SiteAdmin extends User {
    SiteAdmin(Integer userID, String name, String email, String phoneNo, String password) {
        super(userID, name, email, phoneNo, Status.R_ADMIN, password, null);
    }

    void validateEventReport(EventReport report, String notes) { report.validate(notes); }
    void requestAdditionalInfo(EventReport report, String notes) { report.returnForInfo(notes); }

    /** Decides a group establishment request. */
    Group decide(Request request, boolean approve) { return request.decide(approve); }
}

// ============================================================================
// GROUP AND AREA (aggregation)
// ============================================================================
class Group {
    Integer groupID, groupRank;
    String groupName, groupStatus, description = "";
    Area area;                                              // association: group -> area
    GroupLeader leader;                                     // association: group -> leader
    final List<GroupMember> members = new ArrayList<>();    // aggregation: group o-- members
    final List<Event> events = new ArrayList<>();           // aggregation: group o-- events

    Group(Integer groupID, String groupName, String groupStatus, Integer groupRank) {
        this.groupID = groupID;
        this.groupName = groupName;
        this.groupStatus = groupStatus;
        this.groupRank = groupRank;
    }

    boolean isActive() { return Status.ACTIVE.equals(groupStatus); }

    /** Adding a member also subscribes it (Observer) to every event of the group. */
    void addMember(GroupMember m) {
        if (!members.contains(m)) {
            members.add(m);
            m.group = this;
            for (Event e : events) e.attach(m);
        }
    }

    void removeMember(GroupMember m) {
        members.remove(m);
        m.group = null;
        for (Event e : events) e.detach(m);
    }

    /** Adding an event subscribes all current members and alerts them. */
    void addEvent(Event e) {
        events.add(e);
        e.group = this;
        for (GroupMember m : members) e.attach(m);
        e.notifyObservers("New event framework established for " + e.eventDate + " at " + e.venue + ".");
    }

    int getValidatedEventCount(String eventType) {
        int n = 0;
        for (Event e : events) {
            if (Status.VALIDATED.equals(e.eventStatus) && (eventType == null || eventType.equals(e.eventType))) n++;
        }
        return n;
    }

    int getScore(String eventType) { return getValidatedEventCount(eventType) * 50 + members.size() * 5; }
    int getScore() { return getScore(null); }

    @Override
    public String toString() { return groupID + " - " + groupName; }
}

class Area {
    Integer areaID;
    String areaName, areaLocation;
    final List<Group> groups = new ArrayList<>();           // aggregation: area o-- groups

    Area(Integer areaID, String areaName, String areaLocation) {
        this.areaID = areaID;
        this.areaName = areaName;
        this.areaLocation = areaLocation;
    }

    void addGroup(Group g) {
        groups.add(g);
        g.area = this;
    }

    List<Group> activeGroups() {
        List<Group> result = new ArrayList<>();
        for (Group g : groups) if (g.isActive()) result.add(g);
        return result;
    }

    @Override
    public String toString() { return areaName; }
}

// ============================================================================
// EVENT (Observer subject) AND ITS COMPOSED PARTS
// ============================================================================
class EventItem {
    Integer itemID;
    String itemName, itemDescription;

    EventItem(Integer itemID, String itemName, String itemDescription) {
        this.itemID = itemID;
        this.itemName = itemName;
        this.itemDescription = itemDescription;
    }
}

class Schedule {
    /** A schedule entry occupies this many minutes; entries closer than this overlap. */
    static final int SLOT_MINUTES = 30;

    LocalDate scheduleDate;
    LocalTime scheduleTime;
    String activity, description;
    boolean deleted;

    Schedule(LocalDate scheduleDate, LocalTime scheduleTime, String activity, String description) {
        this.scheduleDate = scheduleDate;
        this.scheduleTime = scheduleTime;
        this.activity = activity;
        this.description = description;
    }

    boolean overlaps(LocalDate date, LocalTime time) {
        if (deleted || !scheduleDate.equals(date)) return false;
        long diff = Math.abs(java.time.Duration.between(scheduleTime, time).toMinutes());
        return diff < SLOT_MINUTES;
    }
}

class Media {
    Integer mediaID;
    String fileName, mediaType;
    int sizeKB;
    LocalDate uploadDate;
    User uploader;                                          // association
    Event event;                                            // association

    Media(Integer mediaID, String fileName, String mediaType, int sizeKB, LocalDate uploadDate, User uploader) {
        this.mediaID = mediaID;
        this.fileName = fileName;
        this.mediaType = mediaType;
        this.sizeKB = sizeKB;
        this.uploadDate = uploadDate;
        this.uploader = uploader;
    }
}

class Event {
    Integer eventID;
    String eventType, eventDescription, eventStatus;
    LocalDate eventDate;
    String eventName, venue;
    BigDecimal eventFee = BigDecimal.ZERO;
    boolean registrationOpen = true;
    // associations
    Group group;
    GroupLeader leader;
    Area location;
    EventReport report;
    // compositions: parts die with the event
    final List<EventItem> items = new ArrayList<>();
    final List<Schedule> schedules = new ArrayList<>();
    final List<Registration> registrations = new ArrayList<>();
    final List<Media> media = new ArrayList<>();
    final List<MemberReport> memberReports = new ArrayList<>();
    // Observer pattern: subject keeps its observers
    private final List<EventObserver> observers = new ArrayList<>();

    Event(Integer eventID, String eventType, LocalDate eventDate, String eventDescription, String eventStatus) {
        this.eventID = eventID;
        this.eventType = eventType;
        this.eventName = eventType;
        this.eventDate = eventDate;
        this.eventDescription = eventDescription;
        this.eventStatus = eventStatus;
    }

    // ---- Observer pattern ----
    void attach(EventObserver o) { if (!observers.contains(o)) observers.add(o); }
    void detach(EventObserver o) { observers.remove(o); }
    int observerCount() { return observers.size(); }
    void notifyObservers(String message) {
        for (EventObserver o : observers) o.update(this, message);
    }

    // ---- behaviour ----
    void addItem(EventItem item) { items.add(item); }

    void addSchedule(Schedule s) {
        schedules.add(s);
        if (Status.FRAMEWORK.equals(eventStatus)) eventStatus = Status.SCHEDULED;
        notifyObservers("Schedule added: " + s.activity + " on " + s.scheduleDate + " at " + s.scheduleTime + ".");
    }

    Schedule findConflict(LocalDate date, LocalTime time) {
        for (Schedule s : schedules) if (s.overlaps(date, time)) return s;
        return null;
    }

    void changeStatus(String newStatus) {
        eventStatus = newStatus;
        notifyObservers("Event status changed to " + newStatus + ".");
    }

    boolean hasEnded() {
        return Status.HELD.equals(eventStatus) || Status.VALIDATED.equals(eventStatus) || eventDate.isBefore(LocalDate.now());
    }

    boolean canRegister() { return registrationOpen && !hasEnded(); }

    List<Schedule> getActiveSchedules() {
        List<Schedule> active = new ArrayList<>();
        for (Schedule s : schedules) if (!s.deleted) active.add(s);
        return active;
    }

    boolean hasDeletedSchedules() {
        for (Schedule s : schedules) if (s.deleted) return true;
        return false;
    }

    boolean isRegisteredBy(GroupMember m) {
        for (Registration r : registrations) if (r.member == m) return true;
        return false;
    }

    void addRegistration(Registration r) { registrations.add(r); }

    void addMedia(Media m) {
        m.event = this;
        media.add(m);
    }

    void addMemberReport(MemberReport r) { memberReports.add(r); }

    @Override
    public String toString() { return eventID + " - " + eventName + " [" + eventStatus + ", " + eventDate + "]"; }
}

// ============================================================================
// BUILDER PATTERN - builds an Event step by step
// ============================================================================
class EventBuilder {
    private String eventName, eventType, eventDescription, venue;
    private LocalDate eventDate;
    private BigDecimal fee = BigDecimal.ZERO;
    private Area location;
    private Group group;
    private GroupLeader leader;
    private final List<String[]> itemData = new ArrayList<>();

    EventBuilder name(String v) { this.eventName = v; return this; }
    EventBuilder type(String v) { this.eventType = v; return this; }
    EventBuilder description(String v) { this.eventDescription = v; return this; }
    EventBuilder venue(String v) { this.venue = v; return this; }
    EventBuilder date(LocalDate v) { this.eventDate = v; return this; }
    EventBuilder fee(BigDecimal v) { this.fee = v; return this; }
    EventBuilder location(Area v) { this.location = v; return this; }
    EventBuilder group(Group v) { this.group = v; return this; }
    EventBuilder leader(GroupLeader v) { this.leader = v; return this; }
    EventBuilder addItem(String itemName, String itemDescription) {
        itemData.add(new String[]{itemName, itemDescription});
        return this;
    }

    Event build() {
        if (eventName == null || eventType == null || eventDate == null || venue == null
                || location == null || itemData.isEmpty()) {
            throw new IllegalStateException("Event framework is incomplete: name, type, date, venue, location and items are required.");
        }
        Event e = new Event(IdSequence.nextEventID(), eventType, eventDate, eventDescription, Status.FRAMEWORK);
        e.eventName = eventName;
        e.venue = venue;
        e.eventFee = fee;
        e.location = location;
        e.group = group;
        e.leader = leader;
        for (String[] d : itemData) e.addItem(new EventItem(IdSequence.nextItemID(), d[0], d[1]));
        return e;
    }
}

// ============================================================================
// REGISTRATION AND PAYMENT (composition)
// ============================================================================
class Payment {
    Integer paymentID;
    BigDecimal paymentAmount;
    LocalDate paymentDate;
    String paymentMethod;
    String status = Status.PENDING;
    String receiptNo;

    Payment(Integer paymentID, BigDecimal paymentAmount, LocalDate paymentDate, String paymentMethod) {
        this.paymentID = paymentID;
        this.paymentAmount = paymentAmount;
        this.paymentDate = paymentDate;
        this.paymentMethod = paymentMethod;
    }
}

class Registration {
    String registrationNo;
    LocalDate registrationDate;
    String status;
    GroupMember member;                 // association
    Event event;                        // association
    Payment payment;                    // composition: payment belongs to the registration
    String confirmationSentVia = "";

    Registration(String registrationNo, LocalDate registrationDate, String status,
                 GroupMember member, Event event, Payment payment) {
        this.registrationNo = registrationNo;
        this.registrationDate = registrationDate;
        this.status = status;
        this.member = member;
        this.event = event;
        this.payment = payment;
    }

    String getReceipt() {
        return "RECEIPT " + payment.receiptNo + "\n"
                + "Registration No : " + registrationNo + "\n"
                + "Member          : " + member.name + "\n"
                + "Event           : " + event.eventName + " (" + event.eventDate + ")\n"
                + "Amount          : Rs. " + payment.paymentAmount.toPlainString() + "\n"
                + "Payment method  : " + payment.paymentMethod + "  [" + payment.status + "]\n"
                + "Date            : " + registrationDate;
    }
}

// ============================================================================
// REPORTS (inheritance)
// ============================================================================
abstract class Report {
    abstract Integer getID();
    abstract LocalDate getDate();
    abstract String getStatus();
    abstract String getContent();
}

class MemberReport extends Report {
    Integer mReportID;
    LocalDate mReportDate;
    String mReportType, mReportStatus;
    TeamMember author;                  // association
    Event event;                        // association
    String content, attachmentName, feedback = "";
    final List<String> additions = new ArrayList<>();       // extra information uploaded later

    MemberReport(Integer mReportID, LocalDate mReportDate, String mReportType, String mReportStatus,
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
    void append(String info, String fileName) {
        additions.add(info + " [" + fileName + "]");
        mReportStatus = Status.SUBMITTED;
    }

    void markReviewed(String feedback) {
        mReportStatus = Status.REVIEWED;
        this.feedback = feedback == null ? "" : feedback;
        author.receive("Your report for '" + event.eventName + "' was reviewed and approved."
                + (this.feedback.isEmpty() ? "" : " Leader notes: " + this.feedback));
    }

    void returnForInfo(String feedback) {
        mReportStatus = Status.RETURNED;
        this.feedback = feedback;
        author.receive("Additional information requested for your report on '" + event.eventName + "': " + feedback);
    }

    boolean isReviewable() { return Status.SUBMITTED.equals(mReportStatus); }

    @Override Integer getID() { return mReportID; }
    @Override LocalDate getDate() { return mReportDate; }
    @Override String getStatus() { return mReportStatus; }
    @Override String getContent() { return content; }
}

class EventReport extends Report {
    Integer eReportID;
    LocalDate eReportDate;
    String eReportStatus;
    Event event;                        // association
    GroupLeader author;                 // association
    String content = "";
    String feedback = "";

    EventReport(Integer eReportID, LocalDate eReportDate, String eReportStatus,
                Event event, GroupLeader author, String content) {
        this.eReportID = eReportID;
        this.eReportDate = eReportDate;
        this.eReportStatus = eReportStatus;
        this.event = event;
        this.author = author;
        this.content = content;
    }

    boolean isReviewable() { return Status.SUBMITTED.equals(eReportStatus); }

    /** Admin approves: the event becomes Validated and the leader is told. */
    void validate(String notes) {
        eReportStatus = Status.VALIDATED;
        feedback = notes;
        event.changeStatus(Status.VALIDATED);
        author.receive("Your event report for '" + event.eventName + "' was validated. Admin notes: " + notes);
    }

    /** Admin asks for more information: status Returned and the leader is told. */
    void returnForInfo(String notes) {
        eReportStatus = Status.RETURNED;
        feedback = notes;
        author.receive("Additional information requested for '" + event.eventName + "': " + notes);
    }

    @Override Integer getID() { return eReportID; }
    @Override LocalDate getDate() { return eReportDate; }
    @Override String getStatus() { return eReportStatus; }
    @Override String getContent() { return content; }
}

// ============================================================================
// REQUESTS, APPLICATIONS AND CERTIFICATES
// ============================================================================
class Request {
    Integer requestID;
    LocalDate requestDate, approvalDate;
    String requestStatus, groupName, description;
    Area area;                          // association
    GroupLeader requester;              // association
    Group createdGroup;

    Request(Integer requestID, LocalDate requestDate, String groupName, String description,
            Area area, GroupLeader requester) {
        this.requestID = requestID;
        this.requestDate = requestDate;
        this.requestStatus = Status.SUBMITTED;
        this.groupName = groupName;
        this.description = description;
        this.area = area;
        this.requester = requester;
    }

    /** Site admin decision: approval creates the group and makes the requester its leader. */
    Group decide(boolean approve) {
        approvalDate = LocalDate.now();
        if (!approve) {
            requestStatus = Status.REJECTED;
            requester.receive("Your request to establish '" + groupName + "' was rejected.");
            return null;
        }
        requestStatus = Status.APPROVED;
        createdGroup = new Group(IdSequence.nextGroupID(), groupName, Status.ACTIVE, 0);
        createdGroup.description = description;
        area.addGroup(createdGroup);
        createdGroup.leader = requester;
        requester.joinGroup(createdGroup);
        requester.receive("Your group '" + groupName + "' was approved and established.");
        return createdGroup;
    }
}

class TeamApplication {
    Integer applicationID;
    GroupMember applicant;
    Group group;
    String teamName, status = "Interview scheduled";
    LocalDate interviewDate;

    TeamApplication(Integer applicationID, GroupMember applicant, Group group, String teamName, LocalDate interviewDate) {
        this.applicationID = applicationID;
        this.applicant = applicant;
        this.group = group;
        this.teamName = teamName;
        this.interviewDate = interviewDate;
    }
}

class Certificate {
    Integer certificateID;
    String certificateType;
    LocalDate issueDate;
    GroupMember holder;
    Event event;

    Certificate(Integer certificateID, String certificateType, LocalDate issueDate, GroupMember holder, Event event) {
        this.certificateID = certificateID;
        this.certificateType = certificateType;
        this.issueDate = issueDate;
        this.holder = holder;
        this.event = event;
    }
}

// ============================================================================
// ADAPTER PATTERN - third-party services wrapped behind our own interfaces
// ============================================================================
class CardDetails {
    final String number, expiry, cvv;
    CardDetails(String number, String expiry, String cvv) {
        this.number = number;
        this.expiry = expiry;
        this.cvv = cvv;
    }
}

class PaymentResult {
    final boolean success;
    final String message;
    PaymentResult(boolean success, String message) {
        this.success = success;
        this.message = message;
    }
}

/** Target interface the domain expects. */
interface PaymentGatewayAdapter {
    PaymentResult charge(BigDecimal amount, CardDetails card);
}

/** Third-party class that we cannot change: different method names and units. */
class ThirdPartyPaymentGateway {
    static boolean simulateInsufficientFunds = false;       // used by the demo (Exception: payment fails)

    int makeCharge(long amountInPaisa, String cardToken) {
        if (cardToken == null || cardToken.length() < 8) return 400;
        if (simulateInsufficientFunds) return 402;
        return 200;
    }
}

/** Adapter: translates our call into the gateway's call and its codes into a PaymentResult. */
class PaymentGatewayAdapterImpl implements PaymentGatewayAdapter {
    private final ThirdPartyPaymentGateway gateway = new ThirdPartyPaymentGateway();

    @Override
    public PaymentResult charge(BigDecimal amount, CardDetails card) {
        long paisa = amount.multiply(new BigDecimal(100)).longValue();
        int code = gateway.makeCharge(paisa, "tok_" + card.number);
        switch (code) {
            case 200: return new PaymentResult(true, "Payment accepted.");
            case 402: return new PaymentResult(false, "Payment failed: insufficient funds.");
            default:  return new PaymentResult(false, "Payment failed: card was declined.");
        }
    }
}

interface NotificationAdapter {
    /** Sends by email, or by SMS when there is no email; returns where it was sent. */
    String send(String email, String phone, String message);
}

class ThirdPartyMessenger {
    final List<String> outbox = new ArrayList<>();
    void sendEmail(String to, String subject, String body) { outbox.add("EMAIL to " + to + ": " + subject); }
    void sendSms(String number, String text) { outbox.add("SMS to " + number + ": " + text); }
}

class EmailSmsAdapter implements NotificationAdapter {
    private final ThirdPartyMessenger messenger = new ThirdPartyMessenger();

    @Override
    public String send(String email, String phone, String message) {
        if (email != null && !email.trim().isEmpty()) {
            messenger.sendEmail(email, "Eco-Drive notification", message);
            return "email " + email;
        }
        messenger.sendSms(phone, message);
        return "SMS " + phone;
    }
}

class ServicesFactory {
    private static final PaymentGatewayAdapter PAYMENT = new PaymentGatewayAdapterImpl();
    private static final NotificationAdapter NOTIFIER = new EmailSmsAdapter();
    static PaymentGatewayAdapter getPaymentAdapter() { return PAYMENT; }
    static NotificationAdapter getNotificationAdapter() { return NOTIFIER; }
    private ServicesFactory() { }
}

// ============================================================================
// FACADE PATTERN 2 - EcoDriveFacade: single entry point used by all models/controllers
// ============================================================================
class PaymentFailedException extends RuntimeException {
    PaymentFailedException(String message) { super(message); }
}

class JoinResult {
    final GroupMember member;
    final TeamApplication application;      // null when joined as plain Group Member
    final String sentVia;
    JoinResult(GroupMember member, TeamApplication application, String sentVia) {
        this.member = member;
        this.application = application;
        this.sentVia = sentVia;
    }
}

class LeaderboardEntry {
    final int rank;
    final Group group;
    final int validatedEvents, score;
    LeaderboardEntry(int rank, Group group, int validatedEvents, int score) {
        this.rank = rank;
        this.group = group;
        this.validatedEvents = validatedEvents;
        this.score = score;
    }
}

class EcoDriveFacade {
    private final DBFacade db;
    private final PaymentGatewayAdapter payment = ServicesFactory.getPaymentAdapter();
    private final NotificationAdapter notifier = ServicesFactory.getNotificationAdapter();

    EcoDriveFacade(DBFacade db) { this.db = db; }

    DBFacade db() { return db; }

    // ---------------- accounts (sign up / login) ----------------
    List<Area> getAreas() { return db.areas; }

    boolean emailTaken(String email) { return db.emailTaken(email); }
    boolean phoneTaken(String phone) { return db.phoneTaken(phone); }

    /**
     * DATABASE CONNECTION CODE: creates the account row in the users table.
     * roleChoice is User, Group Member, Team Member or Group Leader; the two member choices also join the chosen group.
     */
    User register(String name, String email, String phone, Area area, String password, String roleChoice, Group group, String teamName) {
        assert name != null && !name.isEmpty() && area != null && password != null : "Sanitised input expected";
        if (!email.isEmpty() && db.emailTaken(email)) throw new IllegalStateException("An account with this email already exists.");
        if (!phone.isEmpty() && db.phoneTaken(phone)) throw new IllegalStateException("An account with this phone number already exists.");
        boolean joins = Status.R_MEMBER.equals(roleChoice) || Status.R_TEAM.equals(roleChoice);
        if (joins && (group == null || !group.isActive())) throw new IllegalStateException("Choose an active group to join.");
        User u = Status.R_LEADER.equals(roleChoice)
                ? new GroupLeader(IdSequence.nextUserID(), name, email, phone, password, area)
                : new User(IdSequence.nextUserID(), name, email, phone, Status.R_USER, password, area);
        return db.inTransaction(() -> {
            db.insertUser(u);                                       // INSERT INTO users
            return joins ? joinGroup(u, group, roleChoice, teamName, email, phone).member : u;
        });
    }

    /** UC Login: the users table is checked (email or phone, salted hash); null when the credentials are wrong. */
    User authenticate(String identifier, String password) {
        return db.authenticate(identifier, password);
    }

    int countGroups() { return db.groups.size(); }
    int countEvents() { return db.events.size(); }
    int countUsers() { return db.users.size(); }

    // ---------------- join group ----------------
    List<Group> getActiveGroups(Area area) { return area == null ? new ArrayList<Group>() : area.activeGroups(); }

    JoinResult joinGroup(User user, Group group, String role, String teamName, String email, String phone) {
        assert Access.plainUser(user) : "Only a user without a group can join";
        assert group != null && group.isActive() : "Group must be active";
        String conflict = db.contactConflict(user, email, phone);
        if (conflict != null) throw new IllegalStateException(conflict);
        return db.inTransaction(() -> {
            GroupMember gm = new GroupMember(user);
            gm.updateContact(email, phone);
            db.replaceUser(user, gm);
            group.addMember(gm);
            db.saveUser(gm);                                        // UPDATE users: role, group and contact
            TeamApplication app = null;
            String text;
            if (Status.R_TEAM.equals(role)) {
                app = new TeamApplication(IdSequence.nextApplicationID(), gm, group, teamName, LocalDate.now().plusDays(3));
                db.insertApplication(app, email, phone);            // INSERT INTO team_applications
                text = "You joined " + group.groupName + ". Interview for the " + teamName + " is on " + app.interviewDate + ".";
            } else {
                text = "You joined " + group.groupName + " as a Group Member.";
            }
            String via = notifier.send(email, phone, text);
            gm.receive(text);
            return new JoinResult(gm, app, via);
        });
    }

    // ---------------- establish framework ----------------
    boolean frameworkExists(Group g, String name, String type, LocalDate date, String venue) {
        for (Event e : db.findEventsByGroup(g)) {
            boolean sameName = e.eventName.equalsIgnoreCase(name);
            boolean sameDetails = e.eventType.equals(type) && e.eventDate.equals(date) && e.venue.equalsIgnoreCase(venue);
            if (sameName || sameDetails) return true;
        }
        return false;
    }

    Event establishFramework(GroupLeader leader, EventBuilder builder) {
        assert leader != null && leader.group != null && leader.group.isActive() : "Leader needs an active group";
        builder.location(leader.group.area);
        return db.inTransaction(() -> {
            Event e = leader.establishFramework(builder);   // builds, attaches observers, alerts members
            db.insertEvent(e);                              // DATABASE CONNECTION CODE: INSERT INTO events and event_items
            return e;
        });
    }

    // ---------------- schedules ----------------
    List<Event> getEventsForGroup(Group g) { return db.findEventsByGroup(g); }

    List<Schedule> viewSchedule(GroupMember viewer, Event event) {
        assert viewer.isInGroup(event.group) : "Viewer must be in the event's group";
        assert !event.hasEnded() : "Event must not have ended";
        return event.getActiveSchedules();
    }

    Schedule findScheduleConflict(Event event, LocalDate date, LocalTime time) { return event.findConflict(date, time); }

    Schedule createSchedule(GroupLeader leader, Event event, LocalDate date, LocalTime time, String activity, String description) {
        assert leader.isInGroup(event.group) : "Leader must own the event";
        Schedule clash = event.findConflict(date, time);
        if (clash != null) throw new IllegalStateException("The time overlaps with '" + clash.activity + "' at " + clash.scheduleTime + ".");
        Schedule s = new Schedule(date, time, activity, description);
        return db.inTransaction(() -> {
            event.addSchedule(s);                       // Observer: every member of the group is alerted
            db.insertSchedule(event, s);                // DATABASE CONNECTION CODE: INSERT INTO schedules
            db.saveEventStatus(event);                  // the event becomes 'Scheduled' with its first entry
            return s;
        });
    }

    // ---------------- event reports / ranking ----------------
    List<EventReport> getEventReports() { return db.findAllEventReports(); }

    String validateEventReport(SiteAdmin admin, EventReport report, String notes) {
        assert report.isReviewable() : "Only submitted reports can be reviewed";
        return db.inTransaction(() -> {
            admin.validateEventReport(report, notes);
            db.saveEventReport(report, admin);          // DATABASE CONNECTION CODE: UPDATE event_reports
            db.saveEventStatus(report.event);           // UPDATE events (status Validated)
            generateCertificates(report.event);
            computeRanking();
            db.saveGroupRanks();                        // UPDATE groups (rank)
            return "Group '" + report.event.group.groupName + "' is now ranked #" + report.event.group.groupRank + ".";
        });
    }

    void requestAdditionalInfo(SiteAdmin admin, EventReport report, String notes) {
        assert report.isReviewable() : "Only submitted reports can be reviewed";
        db.inTransaction(() -> {
            admin.requestAdditionalInfo(report, notes);
            db.saveEventReport(report, admin);          // DATABASE CONNECTION CODE: UPDATE event_reports (status Returned)
            return null;
        });
    }

    void generateCertificates(Event event) {
        for (Registration r : event.registrations) {
            String type = r.member instanceof TeamMember ? Status.R_TEAM : Status.R_MEMBER;
            db.insertCertificate(new Certificate(IdSequence.nextCertificateID(), type, LocalDate.now(), r.member, event));   // DATABASE CONNECTION CODE
            r.member.receive("Certificate issued for '" + event.eventName + "'.");
        }
    }

    List<Group> computeRanking() {
        List<Group> ranked = new ArrayList<>(db.groups);
        ranked.sort((a, b) -> Integer.compare(b.getScore(), a.getScore()));
        int rank = 1;
        for (Group g : ranked) g.groupRank = rank++;
        return ranked;
    }

    List<LeaderboardEntry> getLeaderboard(Area area, String eventType) {
        List<Group> list = new ArrayList<>();
        for (Group g : db.groups) if (area == null || g.area == area) list.add(g);
        list.sort((a, b) -> {
            int c = Integer.compare(b.getScore(eventType), a.getScore(eventType));
            return c != 0 ? c : a.groupName.compareTo(b.groupName);
        });
        List<LeaderboardEntry> result = new ArrayList<>();
        int rank = 1;
        for (Group g : list) result.add(new LeaderboardEntry(rank++, g, g.getValidatedEventCount(eventType), g.getScore(eventType)));
        return result;
    }

    // ---------------- member reports ----------------
    List<Event> getReportableEvents(TeamMember member) {
        List<Event> result = new ArrayList<>();
        for (Event e : db.findEventsByGroup(member.group)) if (Status.HELD.equals(e.eventStatus)) result.add(e);
        return result;
    }

    MemberReport findMemberReport(Event event, TeamMember author) {
        for (MemberReport r : event.memberReports) if (r.author == author) return r;
        return null;
    }

    MemberReport submitMemberReport(TeamMember author, Event event, String content, String fileName, boolean addendum) {
        assert author.isInGroup(event.group) : "Team member must belong to the event's group";
        MemberReport existing = findMemberReport(event, author);
        if (!addendum && existing != null) throw new IllegalStateException("A report already exists for this event.");
        if (addendum && existing == null) throw new IllegalStateException("No initial report exists for this event.");
        return db.inTransaction(() -> {
            MemberReport report;
            if (addendum) {
                existing.append(content, fileName);
                db.insertAddition(existing, content, fileName);     // DATABASE CONNECTION CODE: INSERT INTO member_report_additions, UPDATE member_reports
                report = existing;
            } else {
                report = new MemberReport(IdSequence.nextMReportID(), LocalDate.now(), author.teamName, Status.SUBMITTED,
                        event, author, content, fileName);
                db.insertMemberReport(report);                      // DATABASE CONNECTION CODE: INSERT INTO member_reports
                author.submitMemberReport(report);
                event.addMemberReport(report);
            }
            if (event.group.leader != null) {
                event.group.leader.receive(author.name + " submitted a member report for '" + event.eventName + "'.");
            }
            return report;
        });
    }

    List<MemberReport> getMemberReportsForLeader(GroupLeader leader) {
        List<MemberReport> result = new ArrayList<>();
        for (Event e : db.findEventsByGroup(leader.group)) result.addAll(e.memberReports);
        return result;
    }

    void reviewMemberReport(GroupLeader leader, MemberReport report, boolean approve, String feedback) {
        assert report.isReviewable() : "Only submitted reports can be reviewed";
        assert leader.isInGroup(report.event.group) : "Leader can only review reports of the group";
        db.inTransaction(() -> {
            leader.reviewMemberReport(report, approve, feedback);
            db.saveMemberReport(report);                // DATABASE CONNECTION CODE: UPDATE member_reports (status, feedback)
            return null;
        });
    }

    // ---------------- media ----------------
    List<Event> getAccessibleEvents(User user) {
        if (Access.admin(user)) return new ArrayList<>(db.events);
        if (Access.inGroup(user)) return db.findEventsByGroup(((GroupMember) user).group);
        return new ArrayList<>();
    }

    List<Media> getMedia(Event event) { return new ArrayList<>(event.media); }

    // ---------------- group establishment ----------------
    boolean hasPendingRequest(GroupLeader leader) {
        for (Request r : db.requests) if (r.requester == leader && Status.SUBMITTED.equals(r.requestStatus)) return true;
        return false;
    }

    boolean groupNameTaken(Area area, String name) {
        for (Group g : area.groups) if (g.groupName.equalsIgnoreCase(name)) return true;
        for (Request r : db.requests) {
            if (r.area == area && r.groupName.equalsIgnoreCase(name) && Status.SUBMITTED.equals(r.requestStatus)) return true;
        }
        return false;
    }

    Request submitGroupRequest(GroupLeader leader, String groupName, Area area, String description) {
        assert Access.leaderWithoutGroup(leader) : "Only a leader without a group can request one";
        if (hasPendingRequest(leader)) throw new IllegalStateException("You already have a request waiting for review.");
        if (groupNameTaken(area, groupName)) throw new IllegalStateException("A group with this name already exists in " + area.areaName + ".");
        Request r = new Request(IdSequence.nextRequestID(), LocalDate.now(), groupName, description, area, leader);
        return db.inTransaction(() -> {
            db.insertRequest(r);                        // DATABASE CONNECTION CODE: INSERT INTO group_requests
            for (User u : new ArrayList<>(db.users)) if (u instanceof SiteAdmin) u.receive("New group request: " + groupName + " (" + area.areaName + ").");
            return r;
        });
    }

    List<Request> getRequestsOf(GroupLeader leader) {
        List<Request> result = new ArrayList<>();
        for (Request r : db.requests) if (r.requester == leader) result.add(r);
        return result;
    }

    List<Request> getPendingRequests() {
        List<Request> result = new ArrayList<>();
        for (Request r : db.requests) if (Status.SUBMITTED.equals(r.requestStatus)) result.add(r);
        return result;
    }

    Group decideGroupRequest(SiteAdmin admin, Request request, boolean approve) {
        return db.inTransaction(() -> {
            Group g = admin.decide(request, approve);
            if (g != null) {
                db.insertGroup(g);                      // DATABASE CONNECTION CODE: INSERT INTO groups
                db.saveUser(request.requester);         // UPDATE users (group of the new leader)
            }
            db.saveRequest(request);                    // UPDATE group_requests
            return g;
        });
    }

    // ---------------- registration for an event ----------------
    Registration registerForEvent(GroupMember member, Event event, String method,
                                  CardDetails card, String email, String phone) {
        assert member.isInGroup(event.group) : "Member must belong to the event's group";
        assert event.canRegister() : "Registration must be open";
        String conflict = db.contactConflict(member, email, phone);
        if (conflict != null) throw new IllegalStateException(conflict);
        db.inTransaction(() -> {
            member.updateContact(email, phone);
            db.saveUser(member);                        // DATABASE CONNECTION CODE: UPDATE users (contact details)
            return null;
        });

        Payment p = new Payment(IdSequence.nextPaymentID(), event.eventFee, LocalDate.now(), method);
        if (event.eventFee.signum() == 0) {
            p.paymentMethod = "None (free event)";
            p.status = Status.PAID;
        } else if (Status.CARD.equals(method)) {
            PaymentResult result = payment.charge(event.eventFee, card);   // Adapter: card data is never stored
            if (!result.success) {
                p.status = Status.FAILED;
                throw new PaymentFailedException(result.message);
            }
            p.status = Status.PAID;
        } else {
            p.status = Status.PENDING;                  // cash on arrival
        }
        p.receiptNo = "RCPT-" + p.paymentID;

        Registration reg = new Registration(IdSequence.nextRegistrationNo(), LocalDate.now(), "Confirmed", member, event, p);
        String text = "Registered for " + event.eventName + " on " + event.eventDate + ". Registration no. " + reg.registrationNo + ".";
        reg.confirmationSentVia = notifier.send(member.getEmail(), member.phoneNo, text);
        return db.inTransaction(() -> {
            event.addRegistration(reg);
            db.insertRegistration(reg);                 // DATABASE CONNECTION CODE: INSERT INTO registrations and payments (no card data)
            return reg;
        });
    }
}

// ============================================================================
// ENTRY POINT
// ============================================================================
public class Main {
    public static void main(String[] args) {
        // DATABASE CONNECTION CODE: connect to MySQL and load the data before the first screen opens
        try {
            Session.connect();
        } catch (RuntimeException ex) {
            javax.swing.JOptionPane.showMessageDialog(null,
                    "Cannot connect to the database 'ecodrive'.\n" + ex.getMessage()
                            + "\n\nStart MySQL in XAMPP, import ecodrive.sql and put the MySQL JDBC driver (mysql-connector-j .jar) on the classpath.",
                    "Database Error", javax.swing.JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        SwingUtilities.invokeLater(() -> new WelcomeView().setVisible(true));
    }
}
