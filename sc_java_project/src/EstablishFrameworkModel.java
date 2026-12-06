import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Establish a framework for an event: domain access (leader, group, builder, facade). */
class EstablishFrameworkModel {
    GroupLeader leader() { return Session.current instanceof GroupLeader ? (GroupLeader) Session.current : null; }

    boolean exists(Group g, String name, String type, LocalDate date, String venue) {
        return Session.facade.frameworkExists(g, name, type, date, venue);
    }

    /** Builder pattern: the event is assembled step by step, then stored through the facade. */
    Event create(GroupLeader leader, String name, String type, String venue, LocalDate date,
                 String desc, BigDecimal fee, List<String[]> items) {
        EventBuilder builder = new EventBuilder().name(name).type(type).venue(venue).date(date).description(desc).fee(fee);
        for (String[] it : items) builder.addItem(it[0], it[1]);
        return Session.facade.establishFramework(leader, builder);
    }

    String[][] suggestions(String type) {
        switch (type) {
            case "Tree Plantation": return new String[][]{{"Type of tree", "Species planted"}, {"Total trees", "Number of trees planted"}};
            case "Cleanup Drive": return new String[][]{{"Bags collected", "Number of waste bags"}};
            case "Recycling Drive": return new String[][]{{"Recyclables collected", "Weight in kilograms"}};
            case "Awareness Walk": return new String[][]{{"Participants", "Number of walkers"}};
            default: return new String[][]{{"Area restored", "Size of restored area"}};
        }
    }
}
