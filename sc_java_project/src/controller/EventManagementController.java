package controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import model.EventManagementModel.DeleteEventModel;
import model.EventManagementModel.EditEventDetailsModel;
import model.EventManagementModel.EstablishEventFrameworkModel;
import model.EventManagementModel.SubmitEventReportModel;
import model.Events.Event;
import model.Events.EventItem;
import model.Registrations.Registration;
import model.Reports.EventReport;
import model.Result;
import model.Rules;
import model.Support.Access;
import model.Support.Session;
import model.Support.Status;
import model.Users.GroupLeader;

/** EventManagementController: the functions of one screen, one nested class each. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class EventManagementController {
    /** Establish a framework: validation (barricade) in front of the domain. */
    public static class EstablishEventFrameworkController {
        private final EstablishEventFrameworkModel model = new EstablishEventFrameworkModel();
        // CALLED FROM: view/EstablishEventFrameworkView.java -> EstablishEventFrameworkView constructor
        public EstablishEventFrameworkModel model() { return model; }
        // CALLED FROM: view/EstablishEventFrameworkView.java -> EstablishEventFrameworkView constructor
        public boolean allowed() { return Access.activeLeader(Session.current); }

        public String blockedMessage() { return "Only a Group Leader with an active group can use this screen."; }

        /** Returns null when all inputs are valid, otherwise the next thing to fix. */
        // CALLED FROM: view/EstablishEventFrameworkView.java -> EstablishEventFrameworkView constructor
        public String check(String name, String type, String venue, LocalDate date, String desc, int itemCount) {
            if (!allowed()) return blockedMessage();
            String n = Rules.clean(name), v = Rules.clean(venue), d = Rules.cleanText(desc);
            if (n.length() < 3) return "Next: enter the event name (3-50 characters).";
            if (!Rules.TITLE_FINAL.matcher(n).matches()) return "Event name may only have letters, digits, spaces and -.";
            if (type == null) return "Next: choose the event type.";
            if (v.length() < 3) return "Next: enter the event location / venue (3-60 characters).";
            if (date == null || !date.isAfter(LocalDate.now())) return "The event date must be after today.";
            if (d.length() < 10) return "Next: enter a description (10-300 characters).";
            if (itemCount == 0) return "Next: add at least one event item.";
            return null;
        }

        /** Item rules: name 1-30 letters/digits/spaces, details up to 100 characters, no duplicates, max 10. */
        // CALLED FROM: view/EstablishEventFrameworkView.java -> EstablishEventFrameworkView constructor
        public String checkItem(String name, String details, List<String> existingNames) {
            String n = Rules.clean(name);
            if (n.isEmpty()) return "Enter an item name.";
            if (!Rules.ITEM_FINAL.matcher(n).matches() || n.length() > 30) return "Item name: up to 30 letters, digits and spaces.";
            if (Rules.clean(details).length() > 100) return "Item details are limited to 100 characters.";
            if (existingNames.size() >= 10) return "At most 10 items are allowed.";
            for (String e : existingNames) if (e.equalsIgnoreCase(n)) return "This item is already in the list.";
            return null;
        }
        // CALLED FROM: view/EstablishEventFrameworkView.java -> EstablishEventFrameworkView constructor
        public Result establish(String name, String type, String venue, LocalDate date, int fee, String desc, List<String[]> items) {
            String problem = check(name, type, venue, date, desc, items.size());
            if (problem != null) return Result.fail(problem);
            // limit tests on the items (existence + range + uniqueness)
            Set<String> seen = new HashSet<>();
            List<String[]> clean = new ArrayList<>();
            for (String[] it : items) {
                String n = Rules.clean(it[0]), dt = Rules.clean(it[1]);
                if (!seen.add(n.toLowerCase())) return Result.fail("Item '" + n + "' is listed twice.");
                String itemProblem = checkItem(n, dt, new ArrayList<String>());
                if (itemProblem != null) return Result.fail(itemProblem);
                clean.add(new String[]{n, dt});
            }
            if (fee < 0 || fee > 100000) return Result.fail("The registration fee must be between 0 and 100,000.");
            try {
                GroupLeader leader = model.leader();   // DEFINED IN: model/EventManagementModel.java -> EstablishEventFrameworkModel.leader()
                String n = Rules.clean(name), v = Rules.clean(venue), d = Rules.cleanText(desc);
                if (model.exists(leader.group, n, type, date, v)) {   // DEFINED IN: model/EventManagementModel.java -> EstablishEventFrameworkModel.exists()
                    return Result.fail("DUPLICATE", "A framework with the same details already exists in your group.");
                }
                Event e = model.create(leader, n, type, v, date, d, new BigDecimal(fee), clean);   // DEFINED IN: model/EventManagementModel.java -> EstablishEventFrameworkModel.create()
                return Result.ok("Event framework '" + e.eventName + "' established successfully.\nGroup members have been alerted.", e);
            } catch (RuntimeException ex) {
                return Result.fail("System error: " + ex.getMessage());
            }
        }

        /** Text shown in the output box after a successful establishment. */
        // CALLED FROM: view/EstablishEventFrameworkView.java -> EstablishEventFrameworkView constructor
        public String describe(Event e) {
            StringBuilder sb = new StringBuilder();
            sb.append("EVENT FRAMEWORK ESTABLISHED\n")
              .append("Event ID  : ").append(e.eventID).append('\n')
              .append("Name      : ").append(e.eventName).append(" [").append(e.eventType).append("]\n")
              .append("Location  : ").append(e.venue).append(", ").append(e.location.areaName).append('\n')
              .append("Date      : ").append(e.eventDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))).append('\n')
              .append("Fee       : Rs. ").append(e.eventFee.toPlainString()).append('\n')
              .append("Items     : ");
            for (EventItem it : e.items) sb.append(it.itemName).append("; ");
            return sb.toString();
        }
    }


    /** Edit Event Details: field rules are the same as when the framework was created; date and fee can be locked by the domain. */
    public static class EditEventDetailsController {
        private final EditEventDetailsModel model = new EditEventDetailsModel();
        // CALLED FROM: view/EditEventDetailsView.java -> EditEventDetailsView constructor
        public boolean allowed() { return Access.activeLeader(Session.current); }
        // CALLED FROM: view/EditEventDetailsView.java -> EditEventDetailsView constructor
        public String blockedMessage() { return "Only a Group Leader with an active group can edit events."; }
        // CALLED FROM: view/EditEventDetailsView.java -> EditEventDetailsView constructor
        public List<Event> events() { return allowed() ? model.currentEvents() : new java.util.ArrayList<Event>(); }   // DEFINED IN: model/EventManagementModel.java -> EditEventDetailsModel.currentEvents()

        /** The date is fixed while the event has schedule entries. */
        // CALLED FROM: view/EditEventDetailsView.java -> EditEventDetailsView constructor
        public boolean dateLocked(Event e) { return e != null && !e.getActiveSchedules().isEmpty(); }

        /** The fee is fixed once members have registered. */
        // CALLED FROM: view/EditEventDetailsView.java -> EditEventDetailsView constructor
        public boolean feeLocked(Event e) { return e != null && e.participantCount() > 0; }
        // CALLED FROM: view/EditEventDetailsView.java -> EditEventDetailsView constructor
        public String check(Event e, String name, String venue, LocalDate date, int fee, String desc) {
            if (!allowed()) return blockedMessage();
            if (e == null) return "Next: select the event to edit.";
            String n = Rules.clean(name), v = Rules.clean(venue), d = Rules.cleanText(desc);
            if (n.length() < 3) return "Next: enter the event name (3-50 characters).";
            if (!Rules.TITLE_FINAL.matcher(n).matches()) return "Event name may only have letters, digits, spaces and -.";
            if (v.length() < 3) return "Next: enter the event venue (3-60 characters).";
            if (date == null || date.isBefore(LocalDate.now())) return "The event date cannot be in the past.";
            if (fee < 0 || fee > 100000) return "The registration fee must be between 0 and 100,000.";
            if (d.length() < 10) return "Next: enter a description (10-300 characters).";
            BigDecimal f = new BigDecimal(fee);
            String problem = model.editProblem(e, date, f);   // DEFINED IN: model/EventManagementModel.java -> EditEventDetailsModel.editProblem()
            if (problem != null) return problem;
            if (model.duplicate(e, n, date, v)) return "Another event of your group already has this name or the same type, date and venue.";   // DEFINED IN: model/EventManagementModel.java -> EditEventDetailsModel.duplicate()
            boolean same = n.equals(e.eventName) && v.equals(e.venue) && date.equals(e.eventDate)
                    && f.compareTo(e.eventFee) == 0 && d.equals(e.eventDescription);
            if (same) return "Nothing has been changed yet.";
            return null;
        }
        // CALLED FROM: view/EditEventDetailsView.java -> EditEventDetailsView constructor
        public Result save(Event e, String name, String venue, LocalDate date, int fee, String desc) {
            String problem = check(e, name, venue, date, fee, desc);
            if (problem != null) return Result.fail(problem);
            try {
                model.save(e, Rules.clean(name), Rules.clean(venue), date, new BigDecimal(fee), Rules.cleanText(desc));   // DEFINED IN: model/EventManagementModel.java -> EditEventDetailsModel.save()
                return Result.ok("Event '" + e.eventName + "' was updated. Group members have been alerted.");
            } catch (RuntimeException ex) {
                return Result.fail(ex.getMessage());
            }
        }
    }


    /** Delete Event: a reason and an explicit confirmation are required before anything is cancelled. */
    public static class DeleteEventController {
        private final DeleteEventModel model = new DeleteEventModel();
        // CALLED FROM: view/DeleteEventView.java -> DeleteEventView constructor
        public boolean allowed() { return Access.activeLeader(Session.current); }
        // CALLED FROM: view/DeleteEventView.java -> DeleteEventView constructor
        public String blockedMessage() { return "Only a Group Leader with an active group can delete events."; }
        // CALLED FROM: view/DeleteEventView.java -> DeleteEventView constructor
        public List<Event> events() { return allowed() ? model.currentEvents() : new java.util.ArrayList<Event>(); }   // DEFINED IN: model/EventManagementModel.java -> DeleteEventModel.currentEvents()

        /** What the deletion will cause, shown before the leader confirms. */
        // CALLED FROM: view/DeleteEventView.java -> DeleteEventView constructor
        public String consequences(Event e) {
            BigDecimal refund = BigDecimal.ZERO;
            for (Registration r : e.registrations) {
                if (!"Cancelled".equals(r.status) && Status.PAID.equals(r.payment.status)) refund = refund.add(r.payment.paymentAmount);
            }
            return "Event: " + e.eventName + " (" + e.eventType + ") on " + e.eventDate + " at " + e.venue + "\n"
                    + "Status: " + e.eventStatus + " | Schedule entries: " + e.getActiveSchedules().size() + "\n"
                    + "Registered members: " + e.participantCount() + " | Fees to refund: Rs. " + refund.toPlainString() + "\n"
                    + "All registered members are alerted and the event moves to the past events list as Cancelled.";
        }
        // CALLED FROM: view/DeleteEventView.java -> DeleteEventView constructor
        public String check(Event e, String reason, boolean confirmed) {
            if (!allowed()) return blockedMessage();
            if (e == null) return "Next: select the event to delete.";
            if (!e.isCurrent()) return "Only events that have not ended can be deleted.";
            if (Rules.cleanText(reason).length() < 10) return "Next: give the reason (10-200 characters).";
            if (!confirmed) return "Next: tick the confirmation box.";
            return null;
        }
        // CALLED FROM: view/DeleteEventView.java -> DeleteEventView constructor
        public Result delete(Event e, String reason, boolean confirmed) {
            String problem = check(e, reason, confirmed);
            if (problem != null) return Result.fail(problem);
            try {
                model.delete(e, Rules.cleanText(reason));   // DEFINED IN: model/EventManagementModel.java -> DeleteEventModel.delete()
                return Result.ok("Event '" + e.eventName + "' was deleted. Registered members were alerted and refunds issued.");
            } catch (RuntimeException ex) {
                return Result.fail(ex.getMessage());
            }
        }
    }


    /** Submit Event Report: the report text is built from the head count, the value of every event item and a summary. */
    public static class SubmitEventReportController {
        private final SubmitEventReportModel model = new SubmitEventReportModel();
        // CALLED FROM: view/SubmitEventReportView.java -> SubmitEventReportView constructor
        public boolean allowed() { return Access.activeLeader(Session.current); }
        // CALLED FROM: view/SubmitEventReportView.java -> SubmitEventReportView constructor
        public String blockedMessage() { return "Only a Group Leader with an active group can submit event reports."; }
        // CALLED FROM: view/SubmitEventReportView.java -> SubmitEventReportView constructor
        public List<Event> events() { return allowed() ? model.events() : new java.util.ArrayList<Event>(); }   // DEFINED IN: model/EventManagementModel.java -> SubmitEventReportModel.events()

        /** Earlier admin notes, shown when the report was returned. */
        // CALLED FROM: view/SubmitEventReportView.java -> SubmitEventReportView constructor
        public String previousNotes(Event e) {
            if (e == null || e.report == null) return " ";
            return "Returned by the admin: " + e.report.feedback;
        }
        // CALLED FROM: view/SubmitEventReportView.java -> SubmitEventReportView constructor
        public String check(Event e, int participants, String summary) {
            if (!allowed()) return blockedMessage();
            if (e == null) return "Next: select the held event.";
            if (!Status.HELD.equals(e.eventStatus)) return "Reports can only be submitted for events that were held.";
            if (participants < 0 || participants > 1000) return "Participants must be between 0 and 1000.";
            if (Rules.cleanText(summary).length() < 20) return "Next: write the summary (20-1000 characters).";
            return null;
        }

        /** values[i] belongs to e.items.get(i). */
        public String compose(Event e, int participants, int[] values, String summary) {
            StringBuilder sb = new StringBuilder("Participants: " + participants + ".");
            for (int i = 0; i < e.items.size(); i++) sb.append(' ').append(e.items.get(i).itemName).append(": ").append(values[i]).append('.');
            sb.append(" Summary: ").append(Rules.cleanText(summary));
            return sb.toString();
        }
        // CALLED FROM: view/SubmitEventReportView.java -> SubmitEventReportView constructor
        public Result submit(Event e, int participants, int[] values, String summary) {
            String problem = check(e, participants, summary);
            if (problem != null) return Result.fail(problem);
            try {
                EventReport r = model.submit(e, compose(e, participants, values, summary));   // DEFINED IN: model/EventManagementModel.java -> SubmitEventReportModel.submit()
                return Result.ok("Report #" + r.eReportID + " for '" + e.eventName + "' was sent to the Site Admin for validation.");
            } catch (RuntimeException ex) {
                return Result.fail(ex.getMessage());
            }
        }
    }

}
