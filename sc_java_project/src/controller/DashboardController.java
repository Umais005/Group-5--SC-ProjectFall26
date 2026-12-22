package controller;

import javax.swing.JFrame;
import java.util.List;
import model.DashboardModel;
import model.Support.Session;
import view.ScreenSpec;

/** Dashboard controller: role checks decide which use cases can be opened. */
public class DashboardController {
    private final DashboardModel model = new DashboardModel();
    // CALLED FROM: view/DashboardView.java -> DashboardView constructor
    public DashboardModel model() { return model; }
    // CALLED FROM: view/DashboardView.java -> DashboardView constructor
    public boolean canOpen(ScreenSpec uc) { return uc.allowedFor(model.user()); }   // DEFINED IN: model/DashboardModel.java -> DashboardModel.user()
    // CALLED FROM: view/DashboardView.java -> DashboardView constructor
    public String tooltip(ScreenSpec uc) {
        return canOpen(uc) ? "Open: " + uc.name : "Not available for you. Available to: " + uc.who();
    }
    // CALLED FROM: view/DashboardView.java -> DashboardView constructor
    public void open(JFrame from, ScreenSpec uc) {
        // barricade: re-check the pre-condition even though the button was enabled
        if (!canOpen(uc)) return;
        Navigator.show(from, uc.open());   // DEFINED IN: controller/Navigator.java -> Navigator.show()
    }

    public void logout(JFrame from) {
        Session.current = null;
        Navigator.welcome(from);   // DEFINED IN: controller/Navigator.java -> Navigator.welcome()
    }
    // CALLED FROM: view/DashboardView.java -> DashboardView constructor
    public List<String> alerts() { return model.recentAlerts(); }   // DEFINED IN: model/DashboardModel.java -> DashboardModel.recentAlerts()
}

