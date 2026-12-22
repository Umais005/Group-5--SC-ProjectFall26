package view;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import model.Support.Session;

/**
 * Generic working screen built from a {@link ScreenSpec}: one tab per allowed function (no tab strip when there is only one).
 * A tab is built the first time it is opened and rebuilt when another tab of the screen changed data.
 */
public class TabbedScreen extends ScreenFrame {
    private final List<ScreenFunction> functions = new ArrayList<>();
    private final List<JPanel> holders = new ArrayList<>();
    private final List<Boolean> built = new ArrayList<>();
    private final List<Boolean> stale = new ArrayList<>();
    private final JTabbedPane tabs = new JTabbedPane();

    public TabbedScreen(ScreenSpec spec) {
        super(spec.name, spec.description);
        for (ScreenFunction f : spec.functions) {
            if (!f.allowed.test(Session.current)) continue;
            functions.add(f);
            JPanel holder = new JPanel(new BorderLayout());
            holder.setOpaque(false);
            holders.add(holder);
            built.add(false);
            stale.add(false);
        }
        if (functions.isEmpty()) {
            body.add(new JLabel("This screen is not available for your role."), BorderLayout.CENTER);
        } else if (functions.size() == 1) {
            body.add(holders.get(0), BorderLayout.CENTER);
            show(0);
        } else {
            for (int i = 0; i < functions.size(); i++) tabs.addTab(functions.get(i).name, holders.get(i));
            tabs.addChangeListener(e -> show(tabs.getSelectedIndex()));
            body.add(tabs, BorderLayout.CENTER);
            show(0);
        }
        applyStyle();
    }

    /** Builds (or rebuilds) the function panel of the tab when it is shown. */
    private void show(int index) {
        if (index < 0 || index >= functions.size()) return;
        if (built.get(index) && !stale.get(index)) return;
        FunctionPanel panel = functions.get(index).create.get();
        panel.onChange(() -> markOthersStale(index));
        JPanel holder = holders.get(index);
        holder.removeAll();
        holder.add(panel, BorderLayout.CENTER);
        built.set(index, true);
        stale.set(index, false);
        holder.revalidate();
        holder.repaint();
    }

    private void markOthersStale(int except) {
        for (int i = 0; i < stale.size(); i++) if (i != except) stale.set(i, true);
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        tabs.setFont(Theme.BOLD);
        tabs.setForeground(Theme.DARK);
        tabs.setOpaque(false);
        finishLayout();
    }
}

