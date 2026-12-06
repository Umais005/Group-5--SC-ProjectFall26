import java.util.ArrayList;
import java.util.List;

/** Registration for an event: domain access. Card data is passed through to the gateway adapter and never stored. */
class EventRegistrationModel {
    List<Event> openEvents(GroupMember m) {
        List<Event> list = new ArrayList<>();
        for (Event e : Session.facade.getEventsForGroup(m.group)) {
            if (e.canRegister() && !e.isRegisteredBy(m)) list.add(e);
        }
        return list;
    }

    void setInsufficientFunds(boolean on) { ThirdPartyPaymentGateway.simulateInsufficientFunds = on; }

    Registration register(GroupMember m, Event e, String method, CardDetails card, String email, String phone) {
        return Session.facade.registerForEvent(m, e, method, card, email, phone);
    }
}
