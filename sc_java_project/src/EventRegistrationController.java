import java.time.YearMonth;
import java.util.List;

/** Registration for an event: combination tests (method vs card data), Luhn check, expiry check. */
class EventRegistrationController {
    private final EventRegistrationModel model = new EventRegistrationModel();

    EventRegistrationModel model() { return model; }

    boolean allowed() { return Access.inGroup(Session.current); }

    String blockedMessage() { return "You must be part of a group to register for its events."; }

    GroupMember me() { return (GroupMember) Session.current; }

    List<Event> events() { return allowed() ? model.openEvents(me()) : new java.util.ArrayList<>(); }

    boolean isFree(Event e) { return e != null && e.eventFee.signum() == 0; }

    String check(Event e, String method, String cardNo, int month, int year, String cvv, String email, String phone) {
        if (!allowed()) return blockedMessage();
        if (e == null) return "Next: select the event.";
        if (!e.canRegister()) return "Registration for this event is closed.";
        if (e.isRegisteredBy(me())) return "You are already registered for this event.";
        String ce = Rules.clean(email), cp = Rules.clean(phone);
        if (ce.isEmpty() && cp.isEmpty()) return "Enter an email or a phone number for the confirmation.";
        String contact = Rules.contactProblem(ce, cp);
        if (contact != null) return contact;
        if (isFree(e)) return null;
        if (method == null) return "Next: choose the payment method.";
        if (Status.CASH.equals(method)) return null;
        if (!Status.CARD.equals(method)) return "Invalid payment method.";
        if (cardNo == null || cardNo.length() != 16) return "Card number must have exactly 16 digits.";
        if (!Rules.luhn(cardNo)) return "This card number is not valid.";
        if (month < 1 || month > 12 || year < 0) return "Next: choose the card expiry month and year.";
        if (YearMonth.of(year, month).isBefore(YearMonth.now())) return "This card has expired.";
        if (cvv == null || cvv.length() != 3) return "CVV must have exactly 3 digits.";
        return null;
    }

    Result register(Event e, String method, String cardNo, int month, int year, String cvv, String email, String phone, boolean simulateFailure) {
        String problem = check(e, method, cardNo, month, year, cvv, email, phone);
        if (problem != null) return Result.fail(problem);
        String m = isFree(e) ? Status.CASH : method;
        CardDetails card = Status.CARD.equals(m) && !isFree(e)
                ? new CardDetails(cardNo, String.format("%02d/%02d", month, year % 100), cvv) : null;
        try {
            model.setInsufficientFunds(simulateFailure && card != null);
            Registration reg = model.register(me(), e, m, card, Rules.clean(email), Rules.clean(phone));
            return Result.ok(reg.getReceipt() + "\nConfirmation sent via " + reg.confirmationSentVia + ".", reg);
        } catch (PaymentFailedException ex) {
            return Result.fail("PAYMENT", "Payment failed: " + ex.getMessage() + "\nNo registration was made. Try another card or pay cash on arrival.");
        } catch (RuntimeException ex) {
            return Result.fail("Registration failed: " + ex.getMessage());
        } finally {
            model.setInsufficientFunds(false);
        }
    }
}
