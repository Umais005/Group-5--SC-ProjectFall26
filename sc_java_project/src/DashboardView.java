import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Main dashboard: one button per use case, named exactly after the use case. */
public class DashboardView extends ScreenFrame {
    private final DashboardController controller = new DashboardController();
    private final JLabel lblSummary = new JLabel();
    private final JPanel grid = new JPanel(new GridLayout(0, 3, 14, 14));
    private final JTextArea alerts = new JTextArea(6, 40);
    private final JPanel alertPanel = new JPanel(new BorderLayout());
    private final List<JButton> tiles = new ArrayList<>();

    public DashboardView() {
        super("Dashboard", "Choose what you want to do");
        lblSummary.setText(controller.model().summary());
        for (UseCase uc : controller.model().useCases()) {
            JButton b = new JButton(uc.name);
            b.setEnabled(controller.canOpen(uc));
            b.setToolTipText(controller.tooltip(uc));
            b.addActionListener(e -> controller.open(this, uc));
            tiles.add(b);
            grid.add(b);
        }
        alerts.setEditable(false);
        alerts.setLineWrap(true);
        alerts.setWrapStyleWord(true);
        List<String> list = controller.alerts();
        alerts.setText(list.isEmpty() ? "No alerts yet." : String.join("\n", list));
        alertPanel.setBorder(new TitledBorder("Recent alerts"));
        alertPanel.add(new JScrollPane(alerts), BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout());
        top.add(lblSummary, BorderLayout.CENTER);
        body.add(top, BorderLayout.NORTH);
        body.add(InputKit.topAnchored(grid), BorderLayout.CENTER);
        body.add(alertPanel, BorderLayout.SOUTH);
        applyStyle();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblSummary);
        for (JButton b : tiles) Theme.big(b);
        Theme.apply(lblSummary);
        finishLayout();
    }
}
