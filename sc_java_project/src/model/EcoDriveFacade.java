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
import java.io.File;
import java.util.List;
import model.Events.Event;
import model.Events.EventBuilder;
import model.Events.Media;
import model.Events.Schedule;
import model.Groups.Area;
import model.Groups.Group;
import model.Groups.JoinResult;
import model.Groups.LeaderboardEntry;
import model.Registrations.Certificate;
import model.Registrations.Payment;
import model.Registrations.Registration;
import model.Reports.EventReport;
import model.Reports.MemberReport;
import model.Reports.TeamApplication;
import model.Services.CardDetails;
import model.Services.NotificationAdapter;
import model.Services.PaymentFailedException;
import model.Services.PaymentGatewayAdapter;
import model.Services.PaymentResult;
import model.Services.ServicesFactory;
import model.Support.Access;
import model.Support.IdSequence;
import model.Support.Status;
import model.Users.GroupLeader;
import model.Users.GroupMember;
import model.Users.SiteAdmin;
import model.Users.TeamMember;
import model.Users.User;

public class EcoDriveFacade {
    private final DBFacade db;
    private final PaymentGatewayAdapter payment = ServicesFactory.getPaymentAdapter();
    private final NotificationAdapter notifier = ServicesFactory.getNotificationAdapter();

    public EcoDriveFacade(DBFacade db) { this.db = db; }
    // CALLED FROM: model/LeaderBoardModel.java -> LeaderBoardModel.entries()
    public DBFacade db() { return db; }

    // ---------------- accounts (sign up / login) ----------------
    // CALLED FROM: model/GroupAdministrationModel.java -> AddAreaModel.areas(); model/GroupManagementModel.java -> GroupEstablishmentRequestModel.areas(); model/LeaderBoardModel.java -> LeaderBoardModel.areaNames(); model/SignUpModel.java -> SignUpModel.areas(); model/ViewPastEventsModel.java -> ViewPastEventsModel.areas(); model/ViewPastGroupsModel.java -> ViewPastGroupsModel.areas()
    public List<Area> getAreas() { return db.areas; }
    // CALLED FROM: model/SignUpModel.java -> SignUpModel.emailTaken()
    public boolean emailTaken(String email) { return db.emailTaken(email); }   // DEFINED IN: model/DBFacade.java -> DBFacade.emailTaken()
    // CALLED FROM: model/SignUpModel.java -> SignUpModel.phoneTaken()
    public boolean phoneTaken(String phone) { return db.phoneTaken(phone); }   // DEFINED IN: model/DBFacade.java -> DBFacade.phoneTaken()

    /**
     * DATABASE CONNECTION CODE: creates the account row in the users table.
     * roleChoice is User, Group Member, Team Member or Group Leader; the two member choices also join the chosen group.
     */
    // CALLED FROM: model/SignUpModel.java -> SignUpModel.register()
    public User register(String name, String email, String phone, Area area, String password, String roleChoice, Group group, String teamName) {
        assert name != null && !name.isEmpty() && (area != null || Status.R_ADMIN.equals(roleChoice)) && password != null : "Sanitised input expected";
        if (!email.isEmpty() && db.emailTaken(email)) throw new IllegalStateException("An account with this email already exists.");   // DEFINED IN: model/DBFacade.java -> DBFacade.emailTaken()
        if (!phone.isEmpty() && db.phoneTaken(phone)) throw new IllegalStateException("An account with this phone number already exists.");   // DEFINED IN: model/DBFacade.java -> DBFacade.phoneTaken()
        boolean joins = Status.R_MEMBER.equals(roleChoice) || Status.R_TEAM.equals(roleChoice);
        if (joins && (group == null || !group.isActive())) throw new IllegalStateException("Choose an active group to join.");
        User u = Status.R_ADMIN.equals(roleChoice)
                ? new SiteAdmin(IdSequence.nextUserID(), name, email, phone, password)
                : Status.R_LEADER.equals(roleChoice)
                ? new GroupLeader(IdSequence.nextUserID(), name, email, phone, password, area)
                : new User(IdSequence.nextUserID(), name, email, phone, Status.R_USER, password, area);
        return db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            db.insertUser(u);                                       // INSERT INTO users   // DEFINED IN: model/DBFacade.java -> DBFacade.insertUser()
            return joins ? joinGroup(u, group, roleChoice, teamName, email, phone).member : u;
        });
    }

    /** UC Login: the users table is checked (email or phone, salted hash); null when the credentials are wrong. */
    // CALLED FROM: model/LoginModel.java -> LoginModel.authenticate()
    public User authenticate(String identifier, String password) {
        return db.authenticate(identifier, password);   // DEFINED IN: model/DBFacade.java -> DBFacade.authenticate()
    }

    public int countGroups() { return db.groups.size(); }
    public int countEvents() { return db.events.size(); }
    public int countUsers() { return db.users.size(); }

    // ---------------- join group ----------------
    // CALLED FROM: model/JoinGroupModel.java -> JoinGroupModel.groupsFor(); model/SignUpModel.java -> SignUpModel.groupsIn()
    public List<Group> getActiveGroups(Area area) { return area == null ? new ArrayList<Group>() : area.activeGroups(); }
    // CALLED FROM: model/JoinGroupModel.java -> JoinGroupModel.join()
    public JoinResult joinGroup(User user, Group group, String role, String teamName, String email, String phone) {
        assert Access.canJoin(user) : "Only a user without a group or a member can join";
        assert group != null && group.isActive() : "Group must be active";
        if (Access.joinedMember(user)) return joinAnotherGroup((GroupMember) user, group);
        String conflict = db.contactConflict(user, email, phone);   // DEFINED IN: model/DBFacade.java -> DBFacade.contactConflict()
        if (conflict != null) throw new IllegalStateException(conflict);
        return db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            GroupMember gm = new GroupMember(user);
            gm.updateContact(email, phone);
            db.replaceUser(user, gm);   // DEFINED IN: model/DBFacade.java -> DBFacade.replaceUser()
            group.addMember(gm);
            db.saveUser(gm);                                        // UPDATE users: role, group and contact   // DEFINED IN: model/DBFacade.java -> DBFacade.saveUser()
            db.insertMembership(gm, group);   // DEFINED IN: model/DBFacade.java -> DBFacade.insertMembership()
            TeamApplication app = null;
            String text;
            if (Status.R_TEAM.equals(role)) {
                app = new TeamApplication(IdSequence.nextApplicationID(), gm, group, teamName, LocalDate.now().plusDays(3));
                db.insertApplication(app, email, phone);            // INSERT INTO team_applications   // DEFINED IN: model/DBFacade.java -> DBFacade.insertApplication()
                text = "You joined " + group.groupName + ". Interview for the " + teamName + " is on " + app.interviewDate + ".";
            } else {
                text = "You joined " + group.groupName + " as a Group Member.";
            }
            String via = notifier.send(email, phone, text);
            gm.receive(text);
            return new JoinResult(gm, app, via);
        });
    }

    /** A Group / Team Member joins one more group of the same area; the active group stays as it is. */
    private JoinResult joinAnotherGroup(GroupMember gm, Group group) {
        if (gm.isInGroup(group)) throw new IllegalStateException("You already belong to this group.");
        if (gm.area == null || group.area == null || !gm.area.areaID.equals(group.area.areaID))
            throw new IllegalStateException("You can only join groups of your own area (" + (gm.area == null ? "-" : gm.area.areaName) + ").");
        return db.inTransaction(() -> {
            group.addMember(gm);
            db.insertMembership(gm, group);   // DEFINED IN: model/DBFacade.java -> DBFacade.insertMembership()
            String text = "You joined " + group.groupName + " as a " + gm.role + ".";
            String via = notifier.send(gm.hasEmail() ? gm.getEmail() : null, gm.phoneNo, text);
            gm.receive(text);
            return new JoinResult(gm, null, via);
        });
    }

    /** My Groups tab: the chosen joined group becomes the active group used by the other tabs. */
    // CALLED FROM: model/JoinGroupModel.java -> MyGroupsModel.select()
    public void selectGroup(GroupMember m, Group g) {
        assert m.isInGroup(g) : "Only a joined group can be selected";
        m.group = g;
        db.saveUser(m);   // users.group_id = the active group   // DEFINED IN: model/DBFacade.java -> DBFacade.saveUser()
    }

    // ---------------- establish framework ----------------
    // CALLED FROM: model/EventManagementModel.java -> EditEventDetailsModel.duplicate(); model/EventManagementModel.java -> EstablishEventFrameworkModel.exists()
    public boolean frameworkExists(Group g, String name, String type, LocalDate date, String venue) {
        return frameworkExists(g, null, name, type, date, venue);
    }

    /** Same test while editing: the event itself is ignored; cancelled events never clash. */
    // CALLED FROM: model/EventManagementModel.java -> EditEventDetailsModel.duplicate(); model/EventManagementModel.java -> EstablishEventFrameworkModel.exists()
    public boolean frameworkExists(Group g, Event self, String name, String type, LocalDate date, String venue) {
        for (Event e : db.findEventsByGroup(g)) {   // DEFINED IN: model/DBFacade.java -> DBFacade.findEventsByGroup()
            if (e == self || e.isCancelled()) continue;
            boolean sameName = e.eventName.equalsIgnoreCase(name);
            boolean sameDetails = e.eventType.equals(type) && e.eventDate.equals(date) && e.venue.equalsIgnoreCase(venue);
            if (sameName || sameDetails) return true;
        }
        return false;
    }
    // CALLED FROM: model/EventManagementModel.java -> EstablishEventFrameworkModel.create()
    public Event establishFramework(GroupLeader leader, EventBuilder builder) {
        assert leader != null && leader.group != null && leader.group.isActive() : "Leader needs an active group";
        builder.location(leader.group.area);
        return db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            Event e = leader.establishFramework(builder);   // builds, attaches observers, alerts members
            db.insertEvent(e);                              // DATABASE CONNECTION CODE: INSERT INTO events and event_items   // DEFINED IN: model/DBFacade.java -> DBFacade.insertEvent()
            return e;
        });
    }

    // ---------------- event management (edit, delete, report) ----------------
    /** Events of the group that are still to come (ended, cancelled and retired-group events are left out). */
    // CALLED FROM: model/EventManagementModel.java -> DeleteEventModel.currentEvents(); model/EventManagementModel.java -> EditEventDetailsModel.currentEvents(); model/EventScheduleModel.java -> ViewScheduleModel.eventsOf()
    public List<Event> getCurrentEvents(Group g) {
        List<Event> result = new ArrayList<>();
        if (g == null || g.isRetired()) return result;
        for (Event e : db.findEventsByGroup(g)) if (e.isCurrent()) result.add(e);   // DEFINED IN: model/DBFacade.java -> DBFacade.findEventsByGroup()
        return result;
    }

    /** Why the event cannot be edited as asked, or null. Date and fee are protected once schedules or registrations exist. */
    // CALLED FROM: model/EventManagementModel.java -> EditEventDetailsModel.editProblem()
    public String editProblem(Event event, LocalDate date, java.math.BigDecimal fee) {
        if (!event.isCurrent()) return "Only events that have not ended can be edited.";
        if (!date.equals(event.eventDate) && !event.getActiveSchedules().isEmpty())
            return "The date cannot change while the event has schedule entries.";
        if (fee.compareTo(event.eventFee) != 0 && event.participantCount() > 0)
            return "The fee cannot change after members have registered.";
        return null;
    }
    // CALLED FROM: model/EventManagementModel.java -> EditEventDetailsModel.save()
    public void editEvent(GroupLeader leader, Event event, String name, String venue, LocalDate date, java.math.BigDecimal fee, String description) {
        assert Access.activeLeader(leader) && leader.isInGroup(event.group) : "Leader must own the event";
        String problem = editProblem(event, date, fee);
        if (problem != null) throw new IllegalStateException(problem);
        if (frameworkExists(event.group, event, name, event.eventType, date, venue))
            throw new IllegalStateException("Another event of your group already has this name or the same type, date and venue.");
        db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            event.updateDetails(name, venue, date, fee, description);   // Observer: members are alerted
            db.saveEvent(event);                                        // DATABASE CONNECTION CODE: UPDATE events   // DEFINED IN: model/DBFacade.java -> DBFacade.saveEvent()
            return null;
        });
    }

    /** "Delete event": the event is cancelled (kept in the history), registrations are cancelled and paid fees refunded. */
    // CALLED FROM: model/EventManagementModel.java -> DeleteEventModel.delete()
    public void cancelEvent(GroupLeader leader, Event event, String reason) {
        assert Access.activeLeader(leader) && leader.isInGroup(event.group) : "Leader must own the event";
        if (!event.isCurrent()) throw new IllegalStateException("Only events that have not ended can be deleted.");
        db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            event.cancel(reason);
            db.saveEvent(event);                        // DATABASE CONNECTION CODE: UPDATE events (status Cancelled)   // DEFINED IN: model/DBFacade.java -> DBFacade.saveEvent()
            db.saveRegistrationsOf(event);              // UPDATE registrations and payments (refunds)   // DEFINED IN: model/DBFacade.java -> DBFacade.saveRegistrationsOf()
            return null;
        });
    }

    /** Held events of the leader's group that still need a report (none yet, or returned by the admin). */
    // CALLED FROM: model/EventManagementModel.java -> SubmitEventReportModel.events()
    public List<Event> getEventsNeedingReport(GroupLeader leader) {
        List<Event> result = new ArrayList<>();
        if (leader.group == null) return result;
        for (Event e : db.findEventsByGroup(leader.group)) {   // DEFINED IN: model/DBFacade.java -> DBFacade.findEventsByGroup()
            if (Status.HELD.equals(e.eventStatus) && (e.report == null || Status.RETURNED.equals(e.report.eReportStatus))) result.add(e);
        }
        return result;
    }
    // CALLED FROM: model/EventManagementModel.java -> SubmitEventReportModel.submit()
    public EventReport submitEventReport(GroupLeader leader, Event event, String content) {
        assert leader.isInGroup(event.group) : "Leader must own the event";
        if (!Status.HELD.equals(event.eventStatus)) throw new IllegalStateException("Reports can only be submitted for held events.");
        if (event.report != null && !Status.RETURNED.equals(event.report.eReportStatus))
            throw new IllegalStateException("A report for this event is already waiting for review.");
        return db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            boolean isNew = event.report == null;
            EventReport r = leader.submitEventReport(event, content);
            if (isNew) db.insertEventReport(r);         // DATABASE CONNECTION CODE: INSERT INTO event_reports   // DEFINED IN: model/DBFacade.java -> DBFacade.insertEventReport()
            else db.saveEventReportContent(r);          // UPDATE event_reports (re-submitted after 'Returned')   // DEFINED IN: model/DBFacade.java -> DBFacade.saveEventReportContent()
            for (User u : new ArrayList<>(db.users)) if (u instanceof SiteAdmin) u.receive("Event report submitted for '" + event.eventName + "' by " + leader.name + ".");
            return r;
        });
    }

    // ---------------- schedules ----------------
    // CALLED FROM: model/EventRegistrationModel.java -> EventRegistrationModel.openEvents(); model/EventScheduleModel.java -> CreateScheduleModel.openEvents()
    public List<Event> getEventsForGroup(Group g) { return db.findEventsByGroup(g); }   // DEFINED IN: model/DBFacade.java -> DBFacade.findEventsByGroup()
    // CALLED FROM: model/EventScheduleModel.java -> ViewScheduleModel.schedule()
    public List<Schedule> viewSchedule(GroupMember viewer, Event event) {
        assert viewer.isInGroup(event.group) : "Viewer must be in the event's group";
        assert !event.hasEnded() : "Event must not have ended";
        return event.getActiveSchedules();
    }
    // CALLED FROM: model/EventScheduleModel.java -> CreateScheduleModel.conflict()
    public Schedule findScheduleConflict(Event event, LocalDate date, LocalTime time) { return event.findConflict(date, time); }
    // CALLED FROM: model/EventScheduleModel.java -> CreateScheduleModel.create()
    public Schedule createSchedule(GroupLeader leader, Event event, LocalDate date, LocalTime time, String activity, String description) {
        assert leader.isInGroup(event.group) : "Leader must own the event";
        Schedule clash = event.findConflict(date, time);
        if (clash != null) throw new IllegalStateException("The time overlaps with '" + clash.activity + "' at " + clash.scheduleTime + ".");
        Schedule s = new Schedule(date, time, activity, description);
        return db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            event.addSchedule(s);                       // Observer: every member of the group is alerted
            db.insertSchedule(event, s);                // DATABASE CONNECTION CODE: INSERT INTO schedules   // DEFINED IN: model/DBFacade.java -> DBFacade.insertSchedule()
            db.saveEventStatus(event);                  // the event becomes 'Scheduled' with its first entry   // DEFINED IN: model/DBFacade.java -> DBFacade.saveEventStatus()
            return s;
        });
    }

    // ---------------- event reports / ranking ----------------
    // CALLED FROM: model/EventValidationModel.java -> EventValidationModel.reports()
    public List<EventReport> getEventReports() { return db.findAllEventReports(); }   // DEFINED IN: model/DBFacade.java -> DBFacade.findAllEventReports()
    // CALLED FROM: model/EventValidationModel.java -> EventValidationModel.validate()
    public String validateEventReport(SiteAdmin admin, EventReport report, String notes) {
        assert report.isReviewable() : "Only submitted reports can be reviewed";
        return db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            admin.validateEventReport(report, notes);
            db.saveEventReport(report, admin);          // DATABASE CONNECTION CODE: UPDATE event_reports   // DEFINED IN: model/DBFacade.java -> DBFacade.saveEventReport()
            db.saveEventStatus(report.event);           // UPDATE events (status Validated)   // DEFINED IN: model/DBFacade.java -> DBFacade.saveEventStatus()
            generateCertificates(report.event);
            computeRanking();
            db.saveGroupRanks();                        // UPDATE groups (rank)   // DEFINED IN: model/DBFacade.java -> DBFacade.saveGroupRanks()
            return "Group '" + report.event.group.groupName + "' is now ranked #" + report.event.group.groupRank + ".";
        });
    }
    // CALLED FROM: model/EventValidationModel.java -> EventValidationModel.requestInfo()
    public void requestAdditionalInfo(SiteAdmin admin, EventReport report, String notes) {
        assert report.isReviewable() : "Only submitted reports can be reviewed";
        db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            admin.requestAdditionalInfo(report, notes);
            db.saveEventReport(report, admin);          // DATABASE CONNECTION CODE: UPDATE event_reports (status Returned)   // DEFINED IN: model/DBFacade.java -> DBFacade.saveEventReport()
            return null;
        });
    }

    public void generateCertificates(Event event) {
        for (Registration r : event.registrations) {
            String type = r.member instanceof TeamMember ? Status.R_TEAM : Status.R_MEMBER;
            db.insertCertificate(new Certificate(IdSequence.nextCertificateID(), type, LocalDate.now(), r.member, event));   // DATABASE CONNECTION CODE   // DEFINED IN: model/DBFacade.java -> DBFacade.insertCertificate()
            r.member.receive("Certificate issued for '" + event.eventName + "'.");
        }
    }

    public List<Group> computeRanking() {
        List<Group> ranked = new ArrayList<>();
        for (Group g : db.groups) if (g.isActive()) ranked.add(g);
        ranked.sort((a, b) -> Integer.compare(b.getScore(), a.getScore()));
        int rank = 1;
        for (Group g : ranked) g.groupRank = rank++;
        return ranked;
    }
    // CALLED FROM: model/LeaderBoardModel.java -> LeaderBoardModel.entries()
    public List<LeaderboardEntry> getLeaderboard(Area area, String eventType) {
        List<Group> list = new ArrayList<>();
        for (Group g : db.groups) if (g.isActive() && (area == null || g.area == area)) list.add(g);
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
    // CALLED FROM: model/MemberReportsModel.java -> SubmitMemberReportModel.events()
    public List<Event> getReportableEvents(TeamMember member) {
        List<Event> result = new ArrayList<>();
        for (Event e : db.findEventsByGroup(member.group)) if (Status.HELD.equals(e.eventStatus)) result.add(e);   // DEFINED IN: model/DBFacade.java -> DBFacade.findEventsByGroup()
        return result;
    }
    // CALLED FROM: model/MemberReportsModel.java -> SubmitMemberReportModel.existing()
    public MemberReport findMemberReport(Event event, TeamMember author) {
        for (MemberReport r : event.memberReports) if (r.author == author) return r;
        return null;
    }
    // CALLED FROM: model/MemberReportsModel.java -> SubmitMemberReportModel.submit()
    public MemberReport submitMemberReport(TeamMember author, Event event, String content, String fileName, boolean addendum) {
        assert author.isInGroup(event.group) : "Team member must belong to the event's group";
        MemberReport existing = findMemberReport(event, author);
        if (!addendum && existing != null) throw new IllegalStateException("A report already exists for this event.");
        if (addendum && existing == null) throw new IllegalStateException("No initial report exists for this event.");
        return db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            MemberReport report;
            if (addendum) {
                existing.append(content, fileName);
                db.insertAddition(existing, content, fileName);     // DATABASE CONNECTION CODE: INSERT INTO member_report_additions, UPDATE member_reports   // DEFINED IN: model/DBFacade.java -> DBFacade.insertAddition()
                report = existing;
            } else {
                report = new MemberReport(IdSequence.nextMReportID(), LocalDate.now(), author.teamName, Status.SUBMITTED,
                        event, author, content, fileName);
                db.insertMemberReport(report);                      // DATABASE CONNECTION CODE: INSERT INTO member_reports   // DEFINED IN: model/DBFacade.java -> DBFacade.insertMemberReport()
                author.submitMemberReport(report);
                event.addMemberReport(report);
            }
            if (event.group.leader != null) {
                event.group.leader.receive(author.name + " submitted a member report for '" + event.eventName + "'.");
            }
            return report;
        });
    }
    // CALLED FROM: model/MemberReportsModel.java -> ReviewMemberReportsModel.reports()
    public List<MemberReport> getMemberReportsForLeader(GroupLeader leader) {
        List<MemberReport> result = new ArrayList<>();
        for (Event e : db.findEventsByGroup(leader.group)) result.addAll(e.memberReports);   // DEFINED IN: model/DBFacade.java -> DBFacade.findEventsByGroup()
        return result;
    }
    // CALLED FROM: model/MemberReportsModel.java -> ReviewMemberReportsModel.review()
    public void reviewMemberReport(GroupLeader leader, MemberReport report, boolean approve, String feedback) {
        assert report.isReviewable() : "Only submitted reports can be reviewed";
        assert leader.isInGroup(report.event.group) : "Leader can only review reports of the group";
        db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            leader.reviewMemberReport(report, approve, feedback);
            db.saveMemberReport(report);                // DATABASE CONNECTION CODE: UPDATE member_reports (status, feedback)   // DEFINED IN: model/DBFacade.java -> DBFacade.saveMemberReport()
            return null;
        });
    }

    // ---------------- media ----------------
    /** Events whose media a user may browse: own group (or everything for the admin); cancelled events have no media. */
    // CALLED FROM: model/EventMediaModel.java -> ViewEventMediaModel.events()
    public List<Event> getAccessibleEvents(User user) {
        List<Event> source = new ArrayList<>();
        if (Access.admin(user)) source.addAll(db.events);
        else if (Access.inGroup(user)) source.addAll(db.findEventsByGroup(((GroupMember) user).group));   // DEFINED IN: model/DBFacade.java -> DBFacade.findEventsByGroup()
        List<Event> result = new ArrayList<>();
        for (Event e : source) if (!e.isCancelled()) result.add(e);
        return result;
    }
    // CALLED FROM: model/EventMediaModel.java -> ViewEventMediaModel.media()
    public List<Media> getMedia(Event event) { return new ArrayList<>(event.media); }

    /** Events that have started and can receive media: own group, not cancelled, not a bare framework. */
    // CALLED FROM: model/EventMediaModel.java -> UploadMediaModel.events()
    public List<Event> getUploadableEvents(User user) {
        List<Event> result = new ArrayList<>();
        if (!Access.inGroup(user)) return result;
        for (Event e : db.findEventsByGroup(((GroupMember) user).group)) {   // DEFINED IN: model/DBFacade.java -> DBFacade.findEventsByGroup()
            if (!e.isCancelled() && !Status.FRAMEWORK.equals(e.eventStatus) && !e.eventDate.isAfter(LocalDate.now())) result.add(e);
        }
        return result;
    }

    /** Copies the files into the media directory and records them; the copies are removed again if the database refuses. */
    // CALLED FROM: model/EventMediaModel.java -> UploadMediaModel.upload()
    public List<Media> uploadMedia(User uploader, Event event, List<File> files) {
        assert Access.inGroup(uploader) && ((GroupMember) uploader).isInGroup(event.group) : "Uploader must belong to the event's group";
        List<MediaStorage.Stored> stored = new ArrayList<>();
        try {
            return db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
                List<Media> saved = new ArrayList<>();
                for (File f : files) {
                    MediaStorage.Stored st = MediaStorage.store(f, event);
                    stored.add(st);
                    Media m = new Media(IdSequence.nextMediaID(), st.fileName, st.mediaType, st.sizeKB, LocalDate.now(), uploader);
                    m.filePath = st.relativePath;
                    event.addMedia(m);
                    db.insertMedia(m);                  // DATABASE CONNECTION CODE: INSERT INTO media   // DEFINED IN: model/DBFacade.java -> DBFacade.insertMedia()
                    saved.add(m);
                }
                return saved;
            });
        } catch (RuntimeException ex) {
            for (MediaStorage.Stored st : stored) MediaStorage.delete(st);
            throw ex;
        }
    }

    // ---------------- group establishment ----------------
    // CALLED FROM: model/GroupManagementModel.java -> GroupEstablishmentRequestModel.pending()
    public boolean hasPendingRequest(GroupLeader leader) {
        for (Request r : db.requests) if (r.requester == leader && !r.isUnlock() && r.isPending()) return true;
        return false;
    }
    // CALLED FROM: model/GroupManagementModel.java -> EditGroupDetailsModel.nameTaken(); model/GroupManagementModel.java -> GroupEstablishmentRequestModel.nameTaken()
    public boolean groupNameTaken(Area area, String name) { return groupNameTaken(area, name, null); }

    /** Name already used in the area by any group (also retired ones) or by a pending establishment request. */
    // CALLED FROM: model/GroupManagementModel.java -> EditGroupDetailsModel.nameTaken(); model/GroupManagementModel.java -> GroupEstablishmentRequestModel.nameTaken()
    public boolean groupNameTaken(Area area, String name, Group self) {
        for (Group g : area.groups) if (g != self && g.groupName.equalsIgnoreCase(name)) return true;
        for (Request r : db.requests) {
            if (!r.isUnlock() && r.area == area && r.groupName.equalsIgnoreCase(name) && r.isPending()) return true;
        }
        return false;
    }
    // CALLED FROM: model/GroupManagementModel.java -> GroupEstablishmentRequestModel.submit()
    public Request submitGroupRequest(GroupLeader leader, String groupName, Area area, String description) {
        assert Access.leaderWithoutGroup(leader) : "Only a leader without a group can request one";
        if (hasPendingRequest(leader)) throw new IllegalStateException("You already have a request waiting for review.");
        if (groupNameTaken(area, groupName)) throw new IllegalStateException("A group with this name already exists in " + area.areaName + ".");
        Request r = new Request(IdSequence.nextRequestID(), LocalDate.now(), groupName, description, area, leader);
        return db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            db.insertRequest(r);                        // DATABASE CONNECTION CODE: INSERT INTO group_requests   // DEFINED IN: model/DBFacade.java -> DBFacade.insertRequest()
            notifyAdmins("New group establishment request: " + groupName + " (" + area.areaName + ").");
            return r;
        });
    }
    // CALLED FROM: model/GroupManagementModel.java -> GroupEstablishmentRequestModel.history(); model/GroupManagementModel.java -> RequestGroupUnlockModel.history()
    public List<Request> getRequestsOf(GroupLeader leader) {
        List<Request> result = new ArrayList<>();
        for (Request r : db.requests) if (r.requester == leader) result.add(r);
        return result;
    }
    // CALLED FROM: model/GroupAdministrationModel.java -> ReviewGroupRequestsModel.pending()
    public List<Request> getPendingRequests() {
        List<Request> result = new ArrayList<>();
        for (Request r : db.requests) if (r.isPending()) result.add(r);
        return result;
    }

    /** Admin decision on an establishment or an unlock request. Returns the new group for an approved establishment. */
    // CALLED FROM: model/GroupAdministrationModel.java -> ReviewGroupRequestsModel.decide()
    public Group decideGroupRequest(SiteAdmin admin, Request request, boolean approve, String note) {
        assert request.isPending() : "Only pending requests can be decided";
        return db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            Group g = admin.decide(request, approve, note);
            if (g != null) {
                db.insertGroup(g);                      // DATABASE CONNECTION CODE: INSERT INTO groups   // DEFINED IN: model/DBFacade.java -> DBFacade.insertGroup()
                db.saveUser(request.requester);         // UPDATE users (group of the new leader)   // DEFINED IN: model/DBFacade.java -> DBFacade.saveUser()
                request.groupName = g.groupName;
            }
            if (approve && request.isUnlock()) db.saveGroup(request.targetGroup);   // UPDATE groups (status Active)   // DEFINED IN: model/DBFacade.java -> DBFacade.saveGroup()
            db.saveRequest(request);                    // UPDATE group_requests   // DEFINED IN: model/DBFacade.java -> DBFacade.saveRequest()
            return g;
        });
    }

    // ---------------- group management (leader) ----------------
    // CALLED FROM: model/GroupManagementModel.java -> EditGroupDetailsModel.save()
    public void editGroupDetails(GroupLeader leader, String name, String description) {
        assert Access.leaderWithGroup(leader) : "Leader needs a group";
        Group g = leader.group;
        if (groupNameTaken(g.area, name, g)) throw new IllegalStateException("A group with this name already exists in " + g.area.areaName + ".");
        db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            leader.editGroupDetails(name, description);
            db.saveGroup(g);                            // DATABASE CONNECTION CODE: UPDATE groups   // DEFINED IN: model/DBFacade.java -> DBFacade.saveGroup()
            return null;
        });
    }
    // CALLED FROM: model/GroupManagementModel.java -> RequestGroupUnlockModel.pending()
    public boolean hasPendingUnlock(Group g) {
        for (Request r : db.requests) if (r.isUnlock() && r.targetGroup == g && r.isPending()) return true;
        return false;
    }
    // CALLED FROM: model/GroupManagementModel.java -> RequestGroupUnlockModel.submit()
    public Request submitUnlockRequest(GroupLeader leader, String reason) {
        assert Access.lockedLeader(leader) : "Only the leader of a locked group can ask for an unlock";
        Group g = leader.group;
        if (hasPendingUnlock(g)) throw new IllegalStateException("An unlock request for this group is already waiting for review.");
        Request r = Request.unlock(IdSequence.nextRequestID(), LocalDate.now(), g, reason, leader);
        return db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            db.insertRequest(r);                        // DATABASE CONNECTION CODE: INSERT INTO group_requests (type Unlock)   // DEFINED IN: model/DBFacade.java -> DBFacade.insertRequest()
            notifyAdmins("Unlock request for group '" + g.groupName + "' (" + g.area.areaName + ").");
            return r;
        });
    }

    /**
     * Retire the group: upcoming events are cancelled (refunds), pending unlock requests are closed,
     * members become plain users again and may join another group; the leader may request a new group.
     */
    // CALLED FROM: model/GroupManagementModel.java -> RetireGroupModel.retire()
    public void retireGroup(GroupLeader leader, String reason) {
        assert Access.leaderWithGroup(leader) : "Leader needs a group";
        Group g = leader.group;
        db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            for (Event e : new ArrayList<>(g.events)) {
                if (!e.isCurrent()) continue;
                e.cancel("The group was retired: " + reason);
                db.saveEvent(e);   // DEFINED IN: model/DBFacade.java -> DBFacade.saveEvent()
                db.saveRegistrationsOf(e);   // DEFINED IN: model/DBFacade.java -> DBFacade.saveRegistrationsOf()
            }
            for (Request r : db.requests) {
                if (r.isUnlock() && r.targetGroup == g && r.isPending()) {
                    r.decide(false, "The group was retired.");
                    db.saveRequest(r);   // DEFINED IN: model/DBFacade.java -> DBFacade.saveRequest()
                }
            }
            g.retire(reason);
            for (GroupMember m : new ArrayList<>(g.members)) {
                g.removeMember(m);
                db.deleteMembership(m, g);   // DEFINED IN: model/DBFacade.java -> DBFacade.deleteMembership()
                if (m == leader) {
                    db.saveUser(m);                     // leader keeps the role, group is cleared   // DEFINED IN: model/DBFacade.java -> DBFacade.saveUser()
                    continue;
                }
                if (!m.groups.isEmpty()) {              // member of other groups too: stays a member, another group becomes active
                    m.receive("Group '" + g.groupName + "' was retired by its leader. Your active group is now '" + m.group.groupName + "'.");
                    db.saveUser(m);   // DEFINED IN: model/DBFacade.java -> DBFacade.saveUser()
                    continue;
                }
                m.receive("Group '" + g.groupName + "' was retired by its leader. You can join another group.");
                User plain = new User(m, Status.R_USER);
                db.replaceUser(m, plain);   // DEFINED IN: model/DBFacade.java -> DBFacade.replaceUser()
                db.saveUser(plain);                     // UPDATE users: role User, no group   // DEFINED IN: model/DBFacade.java -> DBFacade.saveUser()
            }
            leader.receive("Group '" + g.groupName + "' was retired. You can request a new group.");
            db.saveGroup(g);                            // UPDATE groups (status Retired, date, reason)   // DEFINED IN: model/DBFacade.java -> DBFacade.saveGroup()
            return null;
        });
    }

    // ---------------- group administration (admin) ----------------
    /** Active groups with nothing planned and no activity for at least the given number of days. */
    // CALLED FROM: model/GroupAdministrationModel.java -> LockInactiveGroupsModel.inactive()
    public List<Group> getInactiveGroups(int days) {
        List<Group> result = new ArrayList<>();
        for (Group g : db.groups) if (g.isInactiveFor(days)) result.add(g);
        result.sort((a, b) -> a.lastActivityDate().compareTo(b.lastActivityDate()));
        return result;
    }
    // CALLED FROM: model/GroupAdministrationModel.java -> LockInactiveGroupsModel.lock()
    public void lockGroups(SiteAdmin admin, List<Group> groups, String reason) {
        db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            for (Group g : groups) {
                if (!g.isActive()) throw new IllegalStateException("'" + g.groupName + "' is not an active group.");
                g.lock(reason);
                db.saveGroup(g);                        // DATABASE CONNECTION CODE: UPDATE groups (status Locked)   // DEFINED IN: model/DBFacade.java -> DBFacade.saveGroup()
            }
            return null;
        });
    }
    // CALLED FROM: model/GroupAdministrationModel.java -> AddAreaModel.nameTaken()
    public boolean areaNameTaken(String name) {
        for (Area a : db.areas) if (a.areaName.equalsIgnoreCase(name)) return true;
        return false;
    }
    // CALLED FROM: model/GroupAdministrationModel.java -> AddAreaModel.add()
    public Area addArea(SiteAdmin admin, String name, String location) {
        if (areaNameTaken(name)) throw new IllegalStateException("A neighborhood named '" + name + "' already exists.");
        return db.inTransaction(() -> db.insertArea(name, location));   // DATABASE CONNECTION CODE: INSERT INTO areas   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction(); model/DBFacade.java -> DBFacade.insertArea()
    }

    // ---------------- history (all users) ----------------
    // CALLED FROM: model/ViewPastEventsModel.java -> ViewPastEventsModel.events()
    public List<Event> getPastEvents() {
        List<Event> result = new ArrayList<>();
        for (Event e : db.events) if (e.hasEnded()) result.add(e);
        result.sort((a, b) -> b.eventDate.compareTo(a.eventDate));
        return result;
    }
    // CALLED FROM: model/ViewPastGroupsModel.java -> ViewPastGroupsModel.groups()
    public List<Group> getPastGroups() {
        List<Group> result = new ArrayList<>();
        for (Group g : db.groups) if (g.isRetired()) result.add(g);
        result.sort((a, b) -> b.retiredDate.compareTo(a.retiredDate));
        return result;
    }

    private void notifyAdmins(String message) {
        for (User u : new ArrayList<>(db.users)) if (u instanceof SiteAdmin) u.receive(message);
    }

    // ---------------- registration for an event ----------------
    // CALLED FROM: model/EventRegistrationModel.java -> EventRegistrationModel.register()
    public Registration registerForEvent(GroupMember member, Event event, String method,
                                  CardDetails card, String email, String phone) {
        assert member.isInGroup(event.group) : "Member must belong to the event's group";
        assert event.canRegister() : "Registration must be open";
        String conflict = db.contactConflict(member, email, phone);   // DEFINED IN: model/DBFacade.java -> DBFacade.contactConflict()
        if (conflict != null) throw new IllegalStateException(conflict);
        db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            member.updateContact(email, phone);
            db.saveUser(member);                        // DATABASE CONNECTION CODE: UPDATE users (contact details)   // DEFINED IN: model/DBFacade.java -> DBFacade.saveUser()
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
        return db.inTransaction(() -> {   // DEFINED IN: model/DBFacade.java -> DBFacade.inTransaction()
            event.addRegistration(reg);
            db.insertRegistration(reg);                 // DATABASE CONNECTION CODE: INSERT INTO registrations and payments (no card data)   // DEFINED IN: model/DBFacade.java -> DBFacade.insertRegistration()
            return reg;
        });
    }
}

