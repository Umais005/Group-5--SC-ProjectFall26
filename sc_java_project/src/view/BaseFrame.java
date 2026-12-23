package view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Common window settings for every screen. */
public abstract class BaseFrame extends JFrame {
    /** The window that is actually on screen: this frame itself, or the frame whose content this screen was moved into. */
    private BaseFrame host = this;

    public BaseFrame(String title) {
        super("Eco-Drive - " + title);
        setSize(1040, 720);
        setMinimumSize(new Dimension(860, 620));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
    }

    public BaseFrame shell() { return host; }

    /**
     * In-window navigation: the content of another screen (welcome, login, sign up, dashboard, working screens)
     * is moved into this window, so the window stays open and no new window appears. The other frame is never shown.
     */
    // CALLED FROM: controller/Navigator.java -> Navigator.show()
    public void adopt(BaseFrame next) {
        setTitle(next.getTitle());
        setContentPane(next.getContentPane());
        next.host = this;
        Dimension d = new Dimension(Math.max(getWidth(), next.getWidth()), Math.max(getHeight(), next.getHeight()));
        if (!d.equals(getSize())) { setSize(d); setLocationRelativeTo(null); }
        revalidate();
        repaint();
    }
}
