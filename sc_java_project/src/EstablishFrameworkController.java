import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Establish a framework: validation (barricade) in front of the domain. */
class EstablishFrameworkController {
    private final EstablishFrameworkModel model = new EstablishFrameworkModel();

    EstablishFrameworkModel model() { return model; }

    boolean allowed() { return Access.activeLeader(Session.current); }

    String blockedMessage() { return "Only a Group Leader with an active group can use this screen."; }

    /** Returns null when all inputs are valid, otherwise the next thing to fix. */
    String check(String name, String type, String venue, LocalDate date, String desc, int itemCount) {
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
    String checkItem(String name, String details, List<String> existingNames) {
        String n = Rules.clean(name);
        if (n.isEmpty()) return "Enter an item name.";
        if (!Rules.ITEM_FINAL.matcher(n).matches() || n.length() > 30) return "Item name: up to 30 letters, digits and spaces.";
        if (Rules.clean(details).length() > 100) return "Item details are limited to 100 characters.";
        if (existingNames.size() >= 10) return "At most 10 items are allowed.";
        for (String e : existingNames) if (e.equalsIgnoreCase(n)) return "This item is already in the list.";
        return null;
    }

    Result establish(String name, String type, String venue, LocalDate date, int fee, String desc, List<String[]> items) {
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
            GroupLeader leader = model.leader();
            String n = Rules.clean(name), v = Rules.clean(venue), d = Rules.cleanText(desc);
            if (model.exists(leader.group, n, type, date, v)) {
                return Result.fail("DUPLICATE", "A framework with the same details already exists in your group.");
            }
            Event e = model.create(leader, n, type, v, date, d, new BigDecimal(fee), clean);
            return Result.ok("Event framework '" + e.eventName + "' established successfully.\nGroup members have been alerted.", e);
        } catch (RuntimeException ex) {
            return Result.fail("System error: " + ex.getMessage());
        }
    }

    /** Text shown in the output box after a successful establishment. */
    String describe(Event e) {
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
