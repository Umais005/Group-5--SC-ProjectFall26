package model;

import java.util.ArrayList;
import java.util.List;
import model.Events.Event;
import model.Registrations.Registration;
import model.Services.CardDetails;
import model.Services.ThirdPartyPaymentGateway;
import model.Groups.Group;
import model.Support.Session;
import model.Users.GroupMember;

/** Registration for an event: domain access. Card data is passed through to the gateway adapter and never stored. */
public class EventRegistrationModel {
    // CALLED FROM: controller/EventRegistrationController.java -> EventRegistrationController.events()
    public List<Event> openEvents(GroupMember m, Group g) {
        List<Event> list = new ArrayList<>();
        for (Event e : Session.facade.getEventsForGroup(g)) {   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getEventsForGroup()
            if (e.canRegister() && !e.isRegisteredBy(m)) list.add(e);
        }
        return list;
    }
    // CALLED FROM: controller/EventRegistrationController.java -> EventRegistrationController.register()
    public void setInsufficientFunds(boolean on) { ThirdPartyPaymentGateway.simulateInsufficientFunds = on; }
    // CALLED FROM: controller/EventRegistrationController.java -> EventRegistrationController.register()
    public Registration register(GroupMember m, Event e, String method, CardDetails card, String email, String phone) {
        return Session.facade.registerForEvent(m, e, method, card, email, phone);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.registerForEvent()
    }
}

