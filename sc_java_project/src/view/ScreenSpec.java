package view;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import model.Users.User;

/**
 * One dashboard entry = one screen. The screen is built from its functions (tabs); a user only sees the
 * functions allowed for their role. To add a use case: write its View/Model/Controller and list it here (see Navigator).
 */
public final class ScreenSpec {
    public final String name, description;
    public final List<ScreenFunction> functions;

    public ScreenSpec(String name, String description, ScreenFunction... functions) {
        this.name = name;
        this.description = description;
        this.functions = new ArrayList<>(Arrays.asList(functions));
    }

    public boolean allowedFor(User u) {
        for (ScreenFunction f : functions) if (f.allowed.test(u)) return true;
        return false;
    }

    /** Tooltip text: which role can use which function. */
    public String who() {
        StringBuilder sb = new StringBuilder();
        for (ScreenFunction f : functions) {
            if (sb.length() > 0) sb.append("; ");
            sb.append(f.name).append(" - ").append(f.who);
        }
        return sb.toString();
    }

    public TabbedScreen open() { return new TabbedScreen(this); }
}

