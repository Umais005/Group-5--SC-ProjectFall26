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
import model.Groups.Area;
import model.Groups.Group;
import model.Registrations.Registration;
import model.Reports.EventReport;
import model.Reports.MemberReport;
import model.Support.IdSequence;
import model.Support.Status;
import model.Users.GroupLeader;
import model.Users.User;

/** Events: events, schedules, media and the event observer. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class Events {
    public static class Event {
        public Integer eventID;
        public String eventType, eventDescription, eventStatus;
        public LocalDate eventDate;
        public String eventName, venue;
        public BigDecimal eventFee = BigDecimal.ZERO;
        public boolean registrationOpen = true;
        public String cancelReason = "";
        // associations
        public Group group;
        public GroupLeader leader;
        public Area location;
        public EventReport report;
        // compositions: parts die with the event
        public final List<EventItem> items = new ArrayList<>();
        public final List<Schedule> schedules = new ArrayList<>();
        public final List<Registration> registrations = new ArrayList<>();
        public final List<Media> media = new ArrayList<>();
        public final List<MemberReport> memberReports = new ArrayList<>();
        // Observer pattern: subject keeps its observers
        private final List<EventObserver> observers = new ArrayList<>();

        public Event(Integer eventID, String eventType, LocalDate eventDate, String eventDescription, String eventStatus) {
            this.eventID = eventID;
            this.eventType = eventType;
            this.eventName = eventType;
            this.eventDate = eventDate;
            this.eventDescription = eventDescription;
            this.eventStatus = eventStatus;
        }

        // ---- Observer pattern ----
        public void attach(EventObserver o) { if (!observers.contains(o)) observers.add(o); }
        public void detach(EventObserver o) { observers.remove(o); }
        public int observerCount() { return observers.size(); }
        public void notifyObservers(String message) {
            for (EventObserver o : observers) o.update(this, message);
        }

        // ---- behaviour ----
        public void addItem(EventItem item) { items.add(item); }

        public void addSchedule(Schedule s) {
            schedules.add(s);
            if (Status.FRAMEWORK.equals(eventStatus)) eventStatus = Status.SCHEDULED;
            notifyObservers("Schedule added: " + s.activity + " on " + s.scheduleDate + " at " + s.scheduleTime + ".");
        }

        public Schedule findConflict(LocalDate date, LocalTime time) {
            for (Schedule s : schedules) if (s.overlaps(date, time)) return s;
            return null;
        }

        public void changeStatus(String newStatus) {
            eventStatus = newStatus;
            notifyObservers("Event status changed to " + newStatus + ".");
        }

        public boolean isCancelled() { return Status.CANCELLED.equals(eventStatus); }

        /** Ended = held, validated, cancelled, or its date has passed. Ended events are left out of selection lists. */
        public boolean hasEnded() {
            return Status.HELD.equals(eventStatus) || Status.VALIDATED.equals(eventStatus) || isCancelled()
                    || eventDate.isBefore(LocalDate.now());
        }

        /** Current = still to come (Framework or Scheduled, date today or later). */
        public boolean isCurrent() { return !hasEnded(); }

        public boolean canRegister() { return registrationOpen && !hasEnded() && group != null && group.isActive(); }

        /** Leader edits the event; members of the group are alerted (Observer). */
        public void updateDetails(String name, String venue, LocalDate date, BigDecimal fee, String description) {
            this.eventName = name;
            this.venue = venue;
            this.eventDate = date;
            this.eventFee = fee;
            this.eventDescription = description;
            notifyObservers("Event details changed: " + date + " at " + venue + (fee.signum() == 0 ? ", free." : ", fee Rs. " + fee.toPlainString() + "."));
        }

        /** Leader deletes (cancels) the event: registrations are cancelled and paid fees refunded. */
        public void cancel(String reason) {
            eventStatus = Status.CANCELLED;
            cancelReason = reason;
            registrationOpen = false;
            for (Registration r : registrations) r.cancel();
            notifyObservers("Event cancelled: " + reason);
        }

        public int participantCount() {
            int n = 0;
            for (Registration r : registrations) if (!"Cancelled".equals(r.status)) n++;
            return n;
        }

        public List<Schedule> getActiveSchedules() {
            List<Schedule> active = new ArrayList<>();
            for (Schedule s : schedules) if (!s.deleted) active.add(s);
            return active;
        }

        public boolean hasDeletedSchedules() {
            for (Schedule s : schedules) if (s.deleted) return true;
            return false;
        }

        public boolean isRegisteredBy(User m) {
            for (Registration r : registrations) if (r.member == m && !"Cancelled".equals(r.status)) return true;
            return false;
        }

        public void addRegistration(Registration r) { registrations.add(r); }

        public void addMedia(Media m) {
            m.event = this;
            media.add(m);
        }

        public void addMemberReport(MemberReport r) { memberReports.add(r); }

        @Override
        public String toString() { return eventID + " - " + eventName + " [" + eventStatus + ", " + eventDate + "]"; }
    }


    // ============================================================================
    // EVENT (Observer subject) AND ITS COMPOSED PARTS
    // ============================================================================
    public static class EventItem {
        public Integer itemID;
        public String itemName, itemDescription;

        public EventItem(Integer itemID, String itemName, String itemDescription) {
            this.itemID = itemID;
            this.itemName = itemName;
            this.itemDescription = itemDescription;
        }
    }


    // ============================================================================
    // BUILDER PATTERN - builds an Event step by step
    // ============================================================================
    public static class EventBuilder {
        private String eventName, eventType, eventDescription, venue;
        private LocalDate eventDate;
        private BigDecimal fee = BigDecimal.ZERO;
        private Area location;
        private Group group;
        private GroupLeader leader;
        private final List<String[]> itemData = new ArrayList<>();

        public EventBuilder name(String v) { this.eventName = v; return this; }
        public EventBuilder type(String v) { this.eventType = v; return this; }
        public EventBuilder description(String v) { this.eventDescription = v; return this; }
        public EventBuilder venue(String v) { this.venue = v; return this; }
        public EventBuilder date(LocalDate v) { this.eventDate = v; return this; }
        public EventBuilder fee(BigDecimal v) { this.fee = v; return this; }
        public EventBuilder location(Area v) { this.location = v; return this; }
        public EventBuilder group(Group v) { this.group = v; return this; }
        public EventBuilder leader(GroupLeader v) { this.leader = v; return this; }
        public EventBuilder addItem(String itemName, String itemDescription) {
            itemData.add(new String[]{itemName, itemDescription});
            return this;
        }

        public Event build() {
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
    // OBSERVER PATTERN - observer interface (subject is Event)
    // ============================================================================
    public interface EventObserver {
        void update(Event event, String message);
    }


    public static class Schedule {
        /** A schedule entry occupies this many minutes; entries closer than this overlap. */
        public static final int SLOT_MINUTES = 30;

        public LocalDate scheduleDate;
        public LocalTime scheduleTime;
        public String activity, description;
        public boolean deleted;

        public Schedule(LocalDate scheduleDate, LocalTime scheduleTime, String activity, String description) {
            this.scheduleDate = scheduleDate;
            this.scheduleTime = scheduleTime;
            this.activity = activity;
            this.description = description;
        }

        public boolean overlaps(LocalDate date, LocalTime time) {
            if (deleted || !scheduleDate.equals(date)) return false;
            long diff = Math.abs(java.time.Duration.between(scheduleTime, time).toMinutes());
            return diff < SLOT_MINUTES;
        }
    }


    public static class Media {
        public Integer mediaID;
        public String fileName, mediaType, filePath = "";              // filePath: copy kept in the media directory ("" for sample data)
        public int sizeKB;
        public LocalDate uploadDate;
        public User uploader;                                          // association
        public Event event;                                            // association

        public Media(Integer mediaID, String fileName, String mediaType, int sizeKB, LocalDate uploadDate, User uploader) {
            this.mediaID = mediaID;
            this.fileName = fileName;
            this.mediaType = mediaType;
            this.sizeKB = sizeKB;
            this.uploadDate = uploadDate;
            this.uploader = uploader;
        }
    }

}
