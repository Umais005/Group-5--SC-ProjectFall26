package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import controller.DashboardController;

/** Main dashboard: one button per use case, named exactly after the use case. */
public class DashboardView extends ScreenFrame {
    private final DashboardController controller = new DashboardController();
    private final JLabel lblSummary = new JLabel();
    private final JTextArea alerts = new JTextArea(8, 40);
    private final JPanel alertPanel = new JPanel(new BorderLayout());

    public DashboardView() {
        super("Dashboard", "Welcome back, " + new DashboardController().model().user().name + " - pick a section from the menu on the left");   // DEFINED IN: controller/DashboardController.java -> DashboardController.model()
        lblSummary.setText(controller.model().summary());   // DEFINED IN: controller/DashboardController.java -> DashboardController.model()
        alerts.setEditable(false);
        alerts.setLineWrap(true);
        alerts.setWrapStyleWord(true);
        List<String> list = controller.alerts();   // DEFINED IN: controller/DashboardController.java -> DashboardController.alerts()
        alerts.setText(list.isEmpty() ? "No alerts yet." : String.join("\n", list));
        alertPanel.setBorder(new TitledBorder("Recent alerts"));
        alertPanel.add(new JScrollPane(alerts), BorderLayout.CENTER);
        body.add(lblSummary, BorderLayout.NORTH);
        body.add(alertPanel, BorderLayout.CENTER);
        applyStyle();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblSummary);
        Theme.apply(lblSummary);
        finishLayout();
    }
}
