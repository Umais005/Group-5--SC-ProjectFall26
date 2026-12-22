package view;

import javax.swing.*;
import java.awt.*;
import controller.Navigator;

/**
 * One use-case function of a screen (for example "Create Schedule"). Every function keeps the MVC split:
 * XView (this panel), XModel and XController. A function is shown as a tab of a {@link TabbedScreen}.
 */
public abstract class FunctionPanel extends JPanel {
    /** Subclasses put their layout into this panel. */
    protected final JPanel body = new JPanel(new BorderLayout(8, 8));
    private final JLabel lblSub = new JLabel();
    private Runnable changeListener = () -> { };

    public FunctionPanel(String subtitle) {
        super(new BorderLayout(0, 6));
        lblSub.setText(subtitle);
        add(lblSub, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        Theme.note(lblSub);
        Theme.apply(lblSub);
        setOpaque(false);
        body.setOpaque(false);
    }

    /** Called by subclasses after they have put their components into the body. */
    protected final void finishLayout() {
        Theme.apply(body);
        body.setOpaque(false);
    }

    /** The screen registers here to hear when this function changed data that other tabs show. */
    public final void onChange(Runnable r) { changeListener = r; }

    /** Call after a successful save so the other tabs of the screen reload their lists. */
    protected final void changed() { changeListener.run(); }

    protected final void goDashboard() {
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w instanceof JFrame) Navigator.dashboard((JFrame) w);   // DEFINED IN: controller/Navigator.java -> Navigator.dashboard()
    }
}

