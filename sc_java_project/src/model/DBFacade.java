package model;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import model.Events.Event;
import model.Events.EventItem;
import model.Events.Media;
import model.Events.Schedule;
import model.Groups.Area;
import model.Groups.Group;
import model.Registrations.Certificate;
import model.Registrations.Payment;
import model.Registrations.Registration;
import model.Reports.EventReport;
import model.Reports.MemberReport;
import model.Reports.TeamApplication;
import model.Support.DatabaseException;
import model.Support.IdSequence;
import model.Support.Security;
import model.Support.Session;
import model.Support.Status;
import model.Users.GroupLeader;
import model.Users.GroupMember;
import model.Users.SiteAdmin;
import model.Users.TeamMember;
import model.Users.User;

public class DBFacade {
    /** Used by User.receive() to store alerts without the domain classes knowing about SQL. */
    private static DBFacade active;

    public final List<Area> areas = new ArrayList<>();
    public final List<Group> groups = new ArrayList<>();
    public final List<User> users = new ArrayList<>();
    public final List<Event> events = new ArrayList<>();
    public final List<Request> requests = new ArrayList<>();
    public final List<TeamApplication> applications = new ArrayList<>();
    public final List<Certificate> certificates = new ArrayList<>();

    private Connection conn;
    private int txDepth;
    private boolean loading;

    public DBFacade() {
        active = this;
        load();
    }

    // ------------------------------------------------------------------ low level JDBC helpers
    private interface RowMapper<T> { T map(ResultSet rs) throws SQLException; }

    private Connection connection() throws SQLException {
        if (conn == null || conn.isClosed() || (txDepth == 0 && !conn.isValid(2))) conn = DatabaseConnection.getConnection();
        return conn;
    }

    private static void bind(PreparedStatement ps, Object[] p) throws SQLException {
        for (int i = 0; i < p.length; i++) {
            Object v = p[i];
            if (v == null) ps.setNull(i + 1, java.sql.Types.NULL);
            else if (v instanceof LocalDate) ps.setDate(i + 1, Date.valueOf((LocalDate) v));
            else if (v instanceof LocalTime) ps.setTime(i + 1, Time.valueOf((LocalTime) v));
            else ps.setObject(i + 1, v);
        }
    }

    private static DatabaseException wrap(SQLException e) {
        String msg;
        switch (e.getErrorCode()) {
            case 1062: msg = "That value already exists in the database (" + e.getMessage() + ")"; break;
            case 3819: case 4025: msg = "A database rule rejected the data (" + e.getMessage() + ")"; break;
            case 1452: msg = "A related record does not exist (" + e.getMessage() + ")"; break;
            default: msg = "Database error: " + e.getMessage();
        }
        return new DatabaseException(msg, e);
    }

    /** INSERT that returns the generated key (or -1 when the table has no generated key). */
    private int insert(String sql, Object... p) {
        try (PreparedStatement ps = connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, p);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { return k.next() ? k.getInt(1) : -1; }
        } catch (SQLException e) { throw wrap(e); }
    }

    private int update(String sql, Object... p) {
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            bind(ps, p);
            return ps.executeUpdate();
        } catch (SQLException e) { throw wrap(e); }
    }

    private <T> List<T> query(String sql, RowMapper<T> mapper, Object... p) {
        List<T> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(mapper.map(rs)); }
        } catch (SQLException e) { throw wrap(e); }
        return list;
    }

    private static Integer intOrNull(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }

    private static LocalDate localDate(ResultSet rs, String col) throws SQLException {
        Date d = rs.getDate(col);
        return d == null ? null : d.toLocalDate();
    }

    /** Events whose day has passed move on by themselves: scheduled ones become Held, bare frameworks are cancelled. */
    private void closeEndedEvents() {
        update("UPDATE events SET event_status = 'Held' WHERE event_status = 'Scheduled' AND event_date < CURDATE()");
        update("UPDATE events SET event_status = 'Cancelled', registration_open = 0, cancel_reason = 'Never scheduled before its date' WHERE event_status = 'Framework' AND event_date < CURDATE()");
    }

    private static String nz(String s) { return s == null ? "" : s; }
    private static String dbn(String s) { return s == null || s.trim().isEmpty() ? null : s; }
    private static Integer idOf(Group g) { return g == null ? null : g.groupID; }

    /** Runs several writes as one unit: all are saved, or none (the objects are reloaded when the database refuses). */
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.addArea(); model/EcoDriveFacade.java -> EcoDriveFacade.cancelEvent(); model/EcoDriveFacade.java -> EcoDriveFacade.createSchedule(); model/EcoDriveFacade.java -> EcoDriveFacade.decideGroupRequest(); model/EcoDriveFacade.java -> EcoDriveFacade.editEvent(); model/EcoDriveFacade.java -> EcoDriveFacade.editGroupDetails() ...
    public <T> T inTransaction(Supplier<T> work) {
        boolean outer = txDepth == 0;
        try {
            if (outer) connection().setAutoCommit(false);
            txDepth++;
            T result;
            try { result = work.get(); } finally { txDepth--; }
            if (outer) { conn.commit(); conn.setAutoCommit(true); }
            return result;
        } catch (SQLException e) {
            if (outer) abort(true);
            throw wrap(e);
        } catch (RuntimeException ex) {
            if (outer) abort(ex instanceof DatabaseException);
            throw ex;
        }
    }

    private void abort(boolean reload) {
        try {
            if (conn != null && !conn.isClosed()) { conn.rollback(); conn.setAutoCommit(true); }
        } catch (SQLException ignored) { /* connection is re-opened on next use */ }
        if (reload) {
            Integer me = Session.current == null ? null : Session.current.userID;
            try { load(); } catch (RuntimeException ignored) { /* database is down; the caller sees the original error */ }
            if (me != null && findById(me) != null) Session.current = findById(me);
        }
    }

    // ------------------------------------------------------------------ loading (SELECT)
    /** Reads every table into the object graph (areas, groups, users, events and their parts, reports, requests...). */
    public final void load() {
        loading = true;
        try {
            closeEndedEvents();
            areas.clear(); groups.clear(); users.clear(); events.clear(); requests.clear(); applications.clear(); certificates.clear();
            Map<Integer, Area> areaById = new HashMap<>();
            Map<Integer, Group> groupById = new HashMap<>();
            Map<Integer, User> userById = new HashMap<>();
            Map<Integer, Event> eventById = new HashMap<>();
            Map<Integer, MemberReport> mreportById = new HashMap<>();

            for (Area a : query("SELECT area_id, area_name, area_location FROM areas ORDER BY area_id",
                    rs -> new Area(rs.getInt("area_id"), rs.getString("area_name"), nz(rs.getString("area_location"))))) {
                areas.add(a);
                areaById.put(a.areaID, a);
            }

            Map<Integer, Integer> leaderOf = new HashMap<>();
            for (Object[] row : query("SELECT group_id, group_name, description, group_status, group_rank, area_id, leader_id,"
                    + " created_date, locked_date, lock_reason, retired_date, retire_reason, members_at_retirement FROM `groups` ORDER BY group_id",
                    rs -> new Object[]{new Group(rs.getInt("group_id"), rs.getString("group_name"), rs.getString("group_status"), rs.getInt("group_rank")),
                            rs.getString("description"), rs.getInt("area_id"), intOrNull(rs, "leader_id"),
                            localDate(rs, "created_date"), localDate(rs, "locked_date"), nz(rs.getString("lock_reason")),
                            localDate(rs, "retired_date"), nz(rs.getString("retire_reason")), rs.getInt("members_at_retirement")})) {
                Group g = (Group) row[0];
                g.description = nz((String) row[1]);
                g.createdDate = row[4] == null ? LocalDate.now() : (LocalDate) row[4];
                g.lockedDate = (LocalDate) row[5];
                g.lockReason = (String) row[6];
                g.retiredDate = (LocalDate) row[7];
                g.retireReason = (String) row[8];
                g.membersAtRetirement = (Integer) row[9];
                areaById.get(row[2]).addGroup(g);
                groups.add(g);
                groupById.put(g.groupID, g);
                if (row[3] != null) leaderOf.put(g.groupID, (Integer) row[3]);
            }

            List<Object[]> memberOf = new ArrayList<>();
            for (User u : query("SELECT user_id, name, email, phone_no, password_hash, salt, role, team_name, area_id, group_id FROM users ORDER BY user_id", rs -> {
                int id = rs.getInt("user_id");
                String name = rs.getString("name"), email = rs.getString("email"), phone = rs.getString("phone_no"), role = rs.getString("role");
                String team = rs.getString("team_name");
                Integer areaId = intOrNull(rs, "area_id");
                Area area = areaId == null ? null : areaById.get(areaId);
                User u;
                switch (role) {
                    case Status.R_ADMIN: u = new SiteAdmin(id, name, email, phone, "x"); break;
                    case Status.R_LEADER: u = new GroupLeader(id, name, email, phone, "x", area); break;
                    case Status.R_TEAM: u = new TeamMember(id, name, email, phone, "x", area, team == null ? Status.TEAM_NAMES[0] : team); break;
                    case Status.R_MEMBER: u = new GroupMember(id, name, email, phone, "x", area); break;
                    default: u = new User(id, name, email, phone, Status.R_USER, "x", area);
                }
                u.restoreCredentials(rs.getString("salt"), rs.getString("password_hash"));
                Integer gid = intOrNull(rs, "group_id");
                if (gid != null) memberOf.add(new Object[]{u, gid});
                return u;
            })) {
                users.add(u);
                userById.put(u.userID, u);
            }
            for (Object[] m : memberOf) {   // users.group_id = the active group: added first, so it stays the active one
                if (m[0] instanceof GroupMember && groupById.containsKey(m[1])) groupById.get(m[1]).addMember((GroupMember) m[0]);
            }
            for (Object[] m : query("SELECT user_id, group_id FROM group_members ORDER BY user_id, group_id",   // all other joined groups
                    rs -> new Object[]{rs.getInt("user_id"), rs.getInt("group_id")})) {
                User mu = userById.get(m[0]);
                if (mu instanceof GroupMember && groupById.containsKey(m[1]) && !groupById.get(m[1]).isRetired()) groupById.get(m[1]).addMember((GroupMember) mu);
            }
            for (Map.Entry<Integer, Integer> e : leaderOf.entrySet()) {
                User l = userById.get(e.getValue());
                if (l instanceof GroupLeader) groupById.get(e.getKey()).leader = (GroupLeader) l;
            }

            for (Object[] row : query("SELECT event_id, event_name, event_type, venue, event_date, event_fee, description, event_status, registration_open, group_id, leader_id, area_id, cancel_reason FROM events ORDER BY event_id",
                    rs -> new Object[]{
                            new Event(rs.getInt("event_id"), rs.getString("event_type"), rs.getDate("event_date").toLocalDate(), rs.getString("description"), rs.getString("event_status")),
                            rs.getString("event_name"), rs.getString("venue"), rs.getBigDecimal("event_fee"), rs.getBoolean("registration_open"),
                            rs.getInt("group_id"), intOrNull(rs, "leader_id"), rs.getInt("area_id"), nz(rs.getString("cancel_reason"))})) {
                Event e = (Event) row[0];
                e.cancelReason = (String) row[8];
                e.eventName = (String) row[1];
                e.venue = (String) row[2];
                e.eventFee = (BigDecimal) row[3];
                e.registrationOpen = (Boolean) row[4];
                e.location = areaById.get(row[7]);
                User l = row[6] == null ? null : userById.get(row[6]);
                if (l instanceof GroupLeader) e.leader = (GroupLeader) l;
                Group g = groupById.get(row[5]);
                g.events.add(e);                                 // no alert is sent while loading
                e.group = g;
                for (GroupMember m : g.members) e.attach(m);     // Observer: members watch their group's events
                events.add(e);
                eventById.put(e.eventID, e);
            }

            for (Object[] row : query("SELECT item_id, event_id, item_name, item_description FROM event_items ORDER BY item_id",
                    rs -> new Object[]{rs.getInt("event_id"), new EventItem(rs.getInt("item_id"), rs.getString("item_name"), nz(rs.getString("item_description")))})) {
                eventById.get(row[0]).addItem((EventItem) row[1]);
            }
            for (Object[] row : query("SELECT event_id, schedule_date, schedule_time, activity, description, deleted FROM schedules ORDER BY schedule_date, schedule_time",
                    rs -> {
                        Schedule s = new Schedule(rs.getDate("schedule_date").toLocalDate(), rs.getTime("schedule_time").toLocalTime(),
                                rs.getString("activity"), nz(rs.getString("description")));
                        s.deleted = rs.getBoolean("deleted");
                        return new Object[]{rs.getInt("event_id"), s};
                    })) {
                eventById.get(row[0]).schedules.add((Schedule) row[1]);
            }

            for (Object[] row : query("SELECT r.registration_no, r.event_id, r.member_id, r.registration_date, r.status, r.confirmation_via,"
                    + " p.payment_id, p.payment_amount, p.payment_date, p.payment_method, p.payment_status, p.receipt_no"
                    + " FROM registrations r JOIN payments p ON p.registration_no = r.registration_no ORDER BY r.registration_no", rs -> {
                Payment p = new Payment(rs.getInt("payment_id"), rs.getBigDecimal("payment_amount"), rs.getDate("payment_date").toLocalDate(), rs.getString("payment_method"));
                p.status = rs.getString("payment_status");
                p.receiptNo = rs.getString("receipt_no");
                return new Object[]{rs.getInt("event_id"), rs.getInt("member_id"), rs.getString("registration_no"),
                        rs.getDate("registration_date").toLocalDate(), rs.getString("status"), nz(rs.getString("confirmation_via")), p};
            })) {
                User m = userById.get(row[1]);
                if (m == null) continue;
                Registration reg = new Registration((String) row[2], (LocalDate) row[3], (String) row[4], m, eventById.get(row[0]), (Payment) row[6]);
                reg.confirmationSentVia = (String) row[5];
                eventById.get(row[0]).addRegistration(reg);
            }
            List<Integer> highest = query("SELECT COALESCE(MAX(CAST(SUBSTRING(registration_no, 5) AS UNSIGNED)), 0) FROM registrations", rs -> rs.getInt(1));
            IdSequence.continueRegistrationAfter(highest.isEmpty() ? 0 : highest.get(0));

            for (Object[] row : query("SELECT ereport_id, event_id, author_id, report_date, content, report_status, admin_notes FROM event_reports ORDER BY ereport_id",
                    rs -> new Object[]{rs.getInt("ereport_id"), rs.getInt("event_id"), rs.getInt("author_id"), rs.getDate("report_date").toLocalDate(),
                            nz(rs.getString("content")), rs.getString("report_status"), nz(rs.getString("admin_notes"))})) {
                Event e = eventById.get(row[1]);
                User a = userById.get(row[2]);
                if (e == null || !(a instanceof GroupLeader)) continue;
                EventReport r = new EventReport((Integer) row[0], (LocalDate) row[3], (String) row[5], e, (GroupLeader) a, (String) row[4]);
                r.feedback = (String) row[6];
                e.report = r;
            }

            for (Object[] row : query("SELECT mreport_id, event_id, author_id, report_type, report_date, content, attachment_name, report_status, feedback FROM member_reports ORDER BY mreport_id",
                    rs -> new Object[]{rs.getInt("mreport_id"), rs.getInt("event_id"), rs.getInt("author_id"), rs.getString("report_type"), rs.getDate("report_date").toLocalDate(),
                            rs.getString("content"), rs.getString("attachment_name"), rs.getString("report_status"), nz(rs.getString("feedback"))})) {
                Event e = eventById.get(row[1]);
                User a = userById.get(row[2]);
                if (e == null || !(a instanceof TeamMember)) continue;
                MemberReport r = new MemberReport((Integer) row[0], (LocalDate) row[4], (String) row[3], (String) row[7], e, (TeamMember) a, (String) row[5], (String) row[6]);
                r.feedback = (String) row[8];
                ((TeamMember) a).submitMemberReport(r);
                e.addMemberReport(r);
                mreportById.put(r.mReportID, r);
            }
            for (Object[] row : query("SELECT mreport_id, content, file_name FROM member_report_additions ORDER BY addition_id",
                    rs -> new Object[]{rs.getInt("mreport_id"), rs.getString("content") + " [" + rs.getString("file_name") + "]"})) {
                MemberReport r = mreportById.get(row[0]);
                if (r != null) r.additions.add((String) row[1]);
            }

            for (Object[] row : query("SELECT media_id, event_id, uploader_id, file_name, media_type, size_kb, upload_date, file_path FROM media ORDER BY media_id",
                    rs -> new Object[]{rs.getInt("event_id"), intOrNull(rs, "uploader_id"),
                            new Media(rs.getInt("media_id"), rs.getString("file_name"), rs.getString("media_type"), rs.getInt("size_kb"), rs.getDate("upload_date").toLocalDate(), null),
                            nz(rs.getString("file_path"))})) {
                Media m = (Media) row[2];
                m.filePath = (String) row[3];
                m.uploader = row[1] == null ? null : userById.get(row[1]);
                eventById.get(row[0]).addMedia(m);
            }

            for (Object[] row : query("SELECT certificate_id, certificate_type, issue_date, holder_id, event_id FROM certificates ORDER BY certificate_id",
                    rs -> new Object[]{rs.getInt("certificate_id"), rs.getString("certificate_type"), rs.getDate("issue_date").toLocalDate(), rs.getInt("holder_id"), rs.getInt("event_id")})) {
                User h = userById.get(row[3]);
                if (h != null && eventById.containsKey(row[4]))
                    certificates.add(new Certificate((Integer) row[0], (String) row[1], (LocalDate) row[2], h, eventById.get(row[4])));
            }

            for (Object[] row : query("SELECT request_id, requester_id, group_name, area_id, description, request_status, request_date, approval_date, created_group_id, request_type, target_group_id, decision_note FROM group_requests ORDER BY request_id",
                    rs -> new Object[]{rs.getInt("request_id"), rs.getInt("requester_id"), rs.getString("group_name"), rs.getInt("area_id"), rs.getString("description"),
                            rs.getString("request_status"), rs.getDate("request_date").toLocalDate(),
                            rs.getDate("approval_date") == null ? null : rs.getDate("approval_date").toLocalDate(), intOrNull(rs, "created_group_id"),
                            rs.getString("request_type"), intOrNull(rs, "target_group_id"), nz(rs.getString("decision_note"))})) {
                User u = userById.get(row[1]);
                if (!(u instanceof GroupLeader)) continue;
                Request r = new Request((Integer) row[0], (LocalDate) row[6], (String) row[2], (String) row[4], areaById.get(row[3]), (GroupLeader) u);
                r.requestStatus = (String) row[5];
                r.approvalDate = (LocalDate) row[7];
                r.createdGroup = row[8] == null ? null : groupById.get(row[8]);
                r.requestType = (String) row[9];
                r.targetGroup = row[10] == null ? null : groupById.get(row[10]);
                r.decisionNote = (String) row[11];
                requests.add(r);
            }

            for (Object[] row : query("SELECT application_id, applicant_id, group_id, team_name, interview_date, status FROM team_applications ORDER BY application_id",
                    rs -> new Object[]{rs.getInt("application_id"), rs.getInt("applicant_id"), rs.getInt("group_id"), rs.getString("team_name"),
                            rs.getDate("interview_date").toLocalDate(), rs.getString("status")})) {
                User u = userById.get(row[1]);
                if (!(u instanceof GroupMember)) continue;
                TeamApplication a = new TeamApplication((Integer) row[0], (GroupMember) u, groupById.get(row[2]), (String) row[3], (LocalDate) row[4]);
                a.status = (String) row[5];
                applications.add(a);
            }

            for (Object[] row : query("SELECT user_id, message FROM notifications ORDER BY notification_id",
                    rs -> new Object[]{rs.getInt("user_id"), rs.getString("message")})) {
                User u = userById.get(row[0]);
                if (u != null) u.restoreInbox((String) row[1]);
            }
        } finally {
            loading = false;
        }
    }

    // ------------------------------------------------------------------ reading helpers
    public Area findArea(String name) {
        for (Area a : areas) if (a.areaName.equals(name)) return a;
        return null;
    }

    public User findById(Integer id) {
        for (User u : users) if (u.userID.equals(id)) return u;
        return null;
    }

    /** Login check against the users table: unknown account or wrong password gives null. */
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.authenticate()
    public User authenticate(String identifier, String password) {
        if (identifier == null || password == null) return null;
        String id = identifier.trim();
        List<Object[]> rows = query("SELECT user_id, salt, password_hash FROM users WHERE LOWER(email) = LOWER(?) OR phone_no = ?",
                rs -> new Object[]{rs.getInt("user_id"), rs.getString("salt"), rs.getString("password_hash")}, id, id);
        if (rows.isEmpty()) return null;
        Object[] r = rows.get(0);
        if (!Security.hash((String) r[1], password).equals(r[2])) return null;
        load();                                                  // fresh copy of everything at login
        return findById((Integer) r[0]);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.emailTaken(); model/EcoDriveFacade.java -> EcoDriveFacade.register()
    public boolean emailTaken(String email) {
        return !query("SELECT user_id FROM users WHERE LOWER(email) = LOWER(?)", rs -> rs.getInt(1), email).isEmpty();
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.phoneTaken(); model/EcoDriveFacade.java -> EcoDriveFacade.register()
    public boolean phoneTaken(String phone) {
        return !query("SELECT user_id FROM users WHERE phone_no = ?", rs -> rs.getInt(1), phone).isEmpty();
    }

    /** Message when the email/phone already belongs to a different account, otherwise null. */
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.joinGroup(); model/EcoDriveFacade.java -> EcoDriveFacade.registerForEvent()
    public String contactConflict(User u, String email, String phone) {
        if (email != null && !email.isEmpty() && !query("SELECT user_id FROM users WHERE LOWER(email) = LOWER(?) AND user_id <> ?", rs -> rs.getInt(1), email, u.userID).isEmpty())
            return "This email address belongs to another account.";
        if (phone != null && !phone.isEmpty() && !query("SELECT user_id FROM users WHERE phone_no = ? AND user_id <> ?", rs -> rs.getInt(1), phone, u.userID).isEmpty())
            return "This phone number belongs to another account.";
        return null;
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.joinGroup(); model/EcoDriveFacade.java -> EcoDriveFacade.retireGroup()
    public void replaceUser(User oldUser, User newUser) {
        int i = users.indexOf(oldUser);
        if (i >= 0) users.set(i, newUser); else users.add(newUser);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.frameworkExists(); model/EcoDriveFacade.java -> EcoDriveFacade.getAccessibleEvents(); model/EcoDriveFacade.java -> EcoDriveFacade.getCurrentEvents(); model/EcoDriveFacade.java -> EcoDriveFacade.getEventsForGroup(); model/EcoDriveFacade.java -> EcoDriveFacade.getEventsNeedingReport(); model/EcoDriveFacade.java -> EcoDriveFacade.getMemberReportsForLeader() ...
    public List<Event> findEventsByGroup(Group g) {
        List<Event> result = new ArrayList<>();
        for (Event e : events) if (e.group == g) result.add(e);
        return result;
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.getEventReports()
    public List<EventReport> findAllEventReports() {
        List<EventReport> result = new ArrayList<>();
        for (Event e : events) if (e.report != null) result.add(e.report);
        return result;
    }

    // ------------------------------------------------------------------ writing (INSERT / UPDATE)
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.register()
    public void insertUser(User u) {
        u.userID = insert("INSERT INTO users (name, email, phone_no, password_hash, salt, role, team_name, area_id, group_id) VALUES (?,?,?,?,?,?,?,?,?)",
                u.name, dbn(u.getEmail()), dbn(u.phoneNo), u.getPasswordHash(), u.getSalt(), u.role, teamOf(u), u.area == null ? null : u.area.areaID, groupOf(u));
        if (!users.contains(u)) users.add(u);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.decideGroupRequest(); model/EcoDriveFacade.java -> EcoDriveFacade.joinGroup(); model/EcoDriveFacade.java -> EcoDriveFacade.registerForEvent(); model/EcoDriveFacade.java -> EcoDriveFacade.retireGroup()
    public void saveUser(User u) {
        update("UPDATE users SET name = ?, email = ?, phone_no = ?, role = ?, team_name = ?, area_id = ?, group_id = ? WHERE user_id = ?",
                u.name, dbn(u.getEmail()), dbn(u.phoneNo), u.role, teamOf(u), u.area == null ? null : u.area.areaID, groupOf(u), u.userID);
    }

    private static String teamOf(User u) { return u instanceof TeamMember ? ((TeamMember) u).teamName : null; }
    /** Joining a group: INSERT INTO group_members (a member can belong to several groups of one area). */
    public void insertMembership(GroupMember m, Group g) {
        update("INSERT IGNORE INTO group_members (user_id, group_id) VALUES (?, ?)", m.userID, g.groupID);
    }

    public void deleteMembership(GroupMember m, Group g) {
        update("DELETE FROM group_members WHERE user_id = ? AND group_id = ?", m.userID, g.groupID);
    }

    private static Integer groupOf(User u) { return u instanceof GroupMember ? idOf(((GroupMember) u).group) : null; }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.decideGroupRequest()
    public void insertGroup(Group g) {
        g.groupID = insert("INSERT INTO `groups` (group_name, description, group_status, group_rank, area_id, leader_id, created_date) VALUES (?,?,?,?,?,?,?)",
                g.groupName, nz(g.description), g.groupStatus, g.groupRank, g.area.areaID, g.leader == null ? null : g.leader.userID, g.createdDate);
        if (!groups.contains(g)) groups.add(g);
    }

    /** Writes every editable group field (details, lock and retire information). */
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.decideGroupRequest(); model/EcoDriveFacade.java -> EcoDriveFacade.editGroupDetails(); model/EcoDriveFacade.java -> EcoDriveFacade.lockGroups(); model/EcoDriveFacade.java -> EcoDriveFacade.retireGroup()
    public void saveGroup(Group g) {
        update("UPDATE `groups` SET group_name = ?, description = ?, group_status = ?, group_rank = ?, locked_date = ?, lock_reason = ?,"
                        + " retired_date = ?, retire_reason = ?, members_at_retirement = ? WHERE group_id = ?",
                g.groupName, nz(g.description), g.groupStatus, g.groupRank, g.lockedDate, nz(g.lockReason),
                g.retiredDate, nz(g.retireReason), g.membersAtRetirement, g.groupID);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.addArea()
    public Area insertArea(String name, String location) {
        int next = 1011;
        for (Area a : areas) next = Math.max(next, a.areaID);
        Area area = new Area(next + 1, name, location);
        insert("INSERT INTO areas (area_id, area_name, area_location) VALUES (?,?,?)", area.areaID, area.areaName, area.areaLocation);
        areas.add(area);
        return area;
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.validateEventReport()
    public void saveGroupRanks() {
        for (Group g : groups) update("UPDATE `groups` SET group_rank = ? WHERE group_id = ?", g.groupRank, g.groupID);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.joinGroup()
    public void insertApplication(TeamApplication a, String email, String phone) {
        a.applicationID = insert("INSERT INTO team_applications (applicant_id, group_id, team_name, interview_date, status, contact_email, contact_phone) VALUES (?,?,?,?,?,?,?)",
                a.applicant.userID, a.group.groupID, a.teamName, a.interviewDate, a.status, dbn(email), dbn(phone));
        applications.add(a);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.establishFramework()
    public void insertEvent(Event e) {
        e.eventID = insert("INSERT INTO events (event_name, event_type, venue, event_date, event_fee, description, event_status, registration_open, group_id, leader_id, area_id) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                e.eventName, e.eventType, e.venue, e.eventDate, e.eventFee, e.eventDescription, e.eventStatus, e.registrationOpen,
                e.group.groupID, e.leader == null ? null : e.leader.userID, e.location.areaID);
        for (EventItem i : e.items) {
            i.itemID = insert("INSERT INTO event_items (event_id, item_name, item_description) VALUES (?,?,?)", e.eventID, i.itemName, nz(i.itemDescription));
        }
        if (!events.contains(e)) events.add(e);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.createSchedule(); model/EcoDriveFacade.java -> EcoDriveFacade.validateEventReport()
    public void saveEventStatus(Event e) { update("UPDATE events SET event_status = ? WHERE event_id = ?", e.eventStatus, e.eventID); }

    /** Edit / delete (cancel) of an event. */
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.cancelEvent(); model/EcoDriveFacade.java -> EcoDriveFacade.editEvent(); model/EcoDriveFacade.java -> EcoDriveFacade.retireGroup()
    public void saveEvent(Event e) {
        update("UPDATE events SET event_name = ?, venue = ?, event_date = ?, event_fee = ?, description = ?, event_status = ?, registration_open = ?, cancel_reason = ? WHERE event_id = ?",
                e.eventName, e.venue, e.eventDate, e.eventFee, e.eventDescription, e.eventStatus, e.registrationOpen, nz(e.cancelReason), e.eventID);
    }

    /** Registration status and payment status after an event was cancelled (refunds). */
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.cancelEvent(); model/EcoDriveFacade.java -> EcoDriveFacade.retireGroup()
    public void saveRegistrationsOf(Event e) {
        for (Registration r : e.registrations) {
            update("UPDATE registrations SET status = ? WHERE registration_no = ?", r.status, r.registrationNo);
            update("UPDATE payments SET payment_status = ? WHERE registration_no = ?", r.payment.status, r.registrationNo);
        }
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.submitEventReport()
    public void insertEventReport(EventReport r) {
        r.eReportID = insert("INSERT INTO event_reports (event_id, author_id, report_date, content, report_status) VALUES (?,?,?,?,?)",
                r.event.eventID, r.author.userID, r.eReportDate, r.content, r.eReportStatus);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.submitEventReport()
    public void saveEventReportContent(EventReport r) {
        update("UPDATE event_reports SET content = ?, report_date = ?, report_status = ? WHERE ereport_id = ?", r.content, r.eReportDate, r.eReportStatus, r.eReportID);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.uploadMedia()
    public void insertMedia(Media m) {
        m.mediaID = insert("INSERT INTO media (event_id, uploader_id, file_name, media_type, size_kb, upload_date, file_path) VALUES (?,?,?,?,?,?,?)",
                m.event.eventID, m.uploader == null ? null : m.uploader.userID, m.fileName, m.mediaType, m.sizeKB, m.uploadDate, nz(m.filePath));
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.createSchedule()
    public void insertSchedule(Event e, Schedule s) {
        insert("INSERT INTO schedules (event_id, schedule_date, schedule_time, activity, description, deleted) VALUES (?,?,?,?,?,?)",
                e.eventID, s.scheduleDate, s.scheduleTime, s.activity, nz(s.description), s.deleted);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.requestAdditionalInfo(); model/EcoDriveFacade.java -> EcoDriveFacade.validateEventReport()
    public void saveEventReport(EventReport r, User admin) {
        update("UPDATE event_reports SET report_status = ?, admin_id = ?, admin_notes = ? WHERE ereport_id = ?",
                r.eReportStatus, admin == null ? null : admin.userID, nz(r.feedback), r.eReportID);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.generateCertificates()
    public void insertCertificate(Certificate c) {
        c.certificateID = insert("INSERT INTO certificates (certificate_type, issue_date, holder_id, event_id) VALUES (?,?,?,?)",
                c.certificateType, c.issueDate, c.holder.userID, c.event.eventID);
        certificates.add(c);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.submitMemberReport()
    public void insertMemberReport(MemberReport r) {
        r.mReportID = insert("INSERT INTO member_reports (event_id, author_id, report_type, report_date, content, attachment_name, report_status, feedback) VALUES (?,?,?,?,?,?,?,?)",
                r.event.eventID, r.author.userID, r.mReportType, r.mReportDate, r.content, r.attachmentName, r.mReportStatus, nz(r.feedback));
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.submitMemberReport()
    public void insertAddition(MemberReport r, String content, String fileName) {
        insert("INSERT INTO member_report_additions (mreport_id, content, file_name) VALUES (?,?,?)", r.mReportID, content, fileName);
        saveMemberReport(r);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.reviewMemberReport()
    public void saveMemberReport(MemberReport r) {
        update("UPDATE member_reports SET report_status = ?, feedback = ? WHERE mreport_id = ?", r.mReportStatus, nz(r.feedback), r.mReportID);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.submitGroupRequest(); model/EcoDriveFacade.java -> EcoDriveFacade.submitUnlockRequest()
    public void insertRequest(Request r) {
        r.requestID = insert("INSERT INTO group_requests (requester_id, group_name, area_id, description, request_status, request_date, request_type, target_group_id) VALUES (?,?,?,?,?,?,?,?)",
                r.requester.userID, r.groupName, r.area.areaID, r.description, r.requestStatus, r.requestDate, r.requestType, idOf(r.targetGroup));
        requests.add(r);
    }
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.decideGroupRequest(); model/EcoDriveFacade.java -> EcoDriveFacade.retireGroup()
    public void saveRequest(Request r) {
        update("UPDATE group_requests SET request_status = ?, approval_date = ?, created_group_id = ?, decision_note = ? WHERE request_id = ?",
                r.requestStatus, r.approvalDate, idOf(r.createdGroup), nz(r.decisionNote), r.requestID);
    }

    /** Stores the registration and its payment; the payment id decides the receipt number. */
    // CALLED FROM: model/EcoDriveFacade.java -> EcoDriveFacade.registerForEvent()
    public void insertRegistration(Registration reg) {
        insert("INSERT INTO registrations (registration_no, event_id, member_id, registration_date, status, contact_email, contact_phone, confirmation_via) VALUES (?,?,?,?,?,?,?,?)",
                reg.registrationNo, reg.event.eventID, reg.member.userID, reg.registrationDate, reg.status,
                dbn(reg.member.getEmail()), dbn(reg.member.phoneNo), nz(reg.confirmationSentVia));
        Payment p = reg.payment;
        p.paymentID = insert("INSERT INTO payments (registration_no, payment_amount, payment_date, payment_method, payment_status) VALUES (?,?,?,?,?)",
                reg.registrationNo, p.paymentAmount, p.paymentDate, p.paymentMethod, p.status);
        p.receiptNo = "RCPT-" + p.paymentID;
        update("UPDATE payments SET receipt_no = ? WHERE payment_id = ?", p.receiptNo, p.paymentID);
    }

    public void insertNotification(User u, String message) {
        insert("INSERT INTO notifications (user_id, message) VALUES (?,?)", u.userID, message.length() > 1000 ? message.substring(0, 1000) : message);
    }

    /** Called by User.receive(); does nothing while data is being loaded or before the user has an id. */
    // CALLED FROM: model/Users.java -> User.receive()
    public static void recordNotification(User u, String message) {
        if (active != null && !active.loading && u.userID != null && u.userID > 0) active.insertNotification(u, message);
    }
}

