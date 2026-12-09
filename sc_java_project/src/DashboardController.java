import javax.swing.JFrame;
import java.util.List;

/** Dashboard controller: role checks decide which use cases can be opened. */
class DashboardController {
    private final DashboardModel model = new DashboardModel();

    DashboardModel model() { return model; }

    boolean canOpen(UseCase uc) { return uc.allowed.test(model.user()); }

    String tooltip(UseCase uc) {
        return canOpen(uc) ? "Open: " + uc.name : "Not available for you. Available to: " + uc.who;
    }

    void open(JFrame from, UseCase uc) {
        // barricade: re-check the pre-condition even though the button was enabled
        if (!canOpen(uc)) return;
        Navigator.show(from, uc.screen.get());
    }

    void logout(JFrame from) {
        Session.current = null;
        Navigator.welcome(from);
    }

    List<String> alerts() { return model.recentAlerts(); }
}
