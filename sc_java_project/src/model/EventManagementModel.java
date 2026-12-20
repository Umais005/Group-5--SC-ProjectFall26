package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import model.Events.Event;
import model.Events.EventBuilder;
import model.Groups.Group;
import model.Reports.EventReport;
import model.Support.Session;
import model.Users.GroupLeader;

/** EventManagementModel: the functions of one screen, one nested class each. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class EventManagementModel {
    /** Establish a framework for an event: domain access (leader, group, builder, facade). */
    public static class EstablishEventFrameworkModel {
        // CALLED FROM: controller/EventManagementController.java -> EstablishEventFrameworkController.establish()
        public GroupLeader leader() { return Session.current instanceof GroupLeader ? (GroupLeader) Session.current : null; }
        // CALLED FROM: controller/EventManagementController.java -> EstablishEventFrameworkController.establish()
        public boolean exists(Group g, String name, String type, LocalDate date, String venue) {
            return Session.facade.frameworkExists(g, name, type, date, venue);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.frameworkExists()
        }

        /** Builder pattern: the event is assembled step by step, then stored through the facade. */
        // CALLED FROM: controller/EventManagementController.java -> EstablishEventFrameworkController.establish()
        public Event create(GroupLeader leader, String name, String type, String venue, LocalDate date,
                     String desc, BigDecimal fee, List<String[]> items) {
            EventBuilder builder = new EventBuilder().name(name).type(type).venue(venue).date(date).description(desc).fee(fee);
            for (String[] it : items) builder.addItem(it[0], it[1]);
            return Session.facade.establishFramework(leader, builder);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.establishFramework()
        }

        public String[][] suggestions(String type) {
            switch (type) {
                case "Tree Plantation": return new String[][]{{"Type of tree", "Species planted"}, {"Total trees", "Number of trees planted"}};
                case "Cleanup Drive": return new String[][]{{"Bags collected", "Number of waste bags"}};
                case "Recycling Drive": return new String[][]{{"Recyclables collected", "Weight in kilograms"}};
                case "Awareness Walk": return new String[][]{{"Participants", "Number of walkers"}};
                default: return new String[][]{{"Area restored", "Size of restored area"}};
            }
        }
    }


    /** Edit Event Details: domain access. */
    public static class EditEventDetailsModel {
        public GroupLeader leader() { return (GroupLeader) Session.current; }

        /** Events of the leader's group that have not ended or been cancelled. */
        // CALLED FROM: controller/EventManagementController.java -> EditEventDetailsController.events()
        public List<Event> currentEvents() { return Session.facade.getCurrentEvents(leader().group); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getCurrentEvents()
        // CALLED FROM: controller/EventManagementController.java -> EditEventDetailsController.check()
        public String editProblem(Event e, LocalDate date, BigDecimal fee) { return Session.facade.editProblem(e, date, fee); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.editProblem()
        // CALLED FROM: controller/EventManagementController.java -> EditEventDetailsController.check()
        public boolean duplicate(Event e, String name, LocalDate date, String venue) {
            return Session.facade.frameworkExists(e.group, e, name, e.eventType, date, venue);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.frameworkExists()
        }
        // CALLED FROM: controller/EventManagementController.java -> EditEventDetailsController.save()
        public void save(Event e, String name, String venue, LocalDate date, BigDecimal fee, String description) {
            Session.facade.editEvent(leader(), e, name, venue, date, fee, description);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.editEvent()
        }
    }


    /** Delete Event: domain access. The event is cancelled and stays in the history. */
    public static class DeleteEventModel {
        public GroupLeader leader() { return (GroupLeader) Session.current; }
        // CALLED FROM: controller/EventManagementController.java -> DeleteEventController.events()
        public List<Event> currentEvents() { return Session.facade.getCurrentEvents(leader().group); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getCurrentEvents()
        // CALLED FROM: controller/EventManagementController.java -> DeleteEventController.delete()
        public void delete(Event e, String reason) { Session.facade.cancelEvent(leader(), e, reason); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.cancelEvent()
    }


    /** Submit Event Report: domain access. */
    public static class SubmitEventReportModel {
        public GroupLeader leader() { return (GroupLeader) Session.current; }
        // CALLED FROM: controller/EventManagementController.java -> SubmitEventReportController.events()
        public List<Event> events() { return Session.facade.getEventsNeedingReport(leader()); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getEventsNeedingReport()
        // CALLED FROM: controller/EventManagementController.java -> SubmitEventReportController.submit()
        public EventReport submit(Event e, String content) { return Session.facade.submitEventReport(leader(), e, content); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.submitEventReport()
    }

}
