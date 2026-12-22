package view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import controller.DashboardController;
import controller.Navigator;
import model.Support.Session;
import model.Users.User;

/**
 * Standard working screen: wood-brown sidebar on the left (one entry per screen the user may open),
 * cream workspace on the right (wider) with a rounded card that holds the screen body.
 */
public abstract class ScreenFrame extends BaseFrame {
    /** Subclasses put their layout into this panel. */
    protected final JPanel body = new JPanel(new BorderLayout(8, 8));
    private final DashboardController nav = new DashboardController();
    private final JLabel lblHeading = new JLabel(), lblSub = new JLabel();
    private final JPanel sidebar = new JPanel();
    /** The window that is actually on screen: this frame itself, or the frame whose content this screen was moved into. */
    private ScreenFrame host = this;

    public ScreenFrame(String title, String subtitle) {
        super(title);
        JPanel root = new JPanel(new BorderLayout());
        setContentPane(root);
        setSize(1280, 780);
        setMinimumSize(new Dimension(1040, 660));
        buildSidebar(title);
        root.add(sidebar, BorderLayout.WEST);

        JPanel card = new Theme.Card();
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(18, 26, 18, 26));
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        lblHeading.setText(title);
        lblSub.setText(subtitle);
        titles.add(lblHeading);
        titles.add(lblSub);
        card.add(titles, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        card.add(scroll, BorderLayout.CENTER);
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.CREAM);
        main.setBorder(new EmptyBorder(22, 26, 22, 26));
        main.add(card, BorderLayout.CENTER);
        root.add(main, BorderLayout.CENTER);
        styleFrame();
    }

    public JFrame shell() { return host; }

    /**
     * In-place navigation: the content (sidebar + workspace) of another screen is moved into this window,
     * so the window stays open and no new window appears. The other frame is never shown.
     */
    // CALLED FROM: controller/Navigator.java -> Navigator.show()
    public void adopt(ScreenFrame next) {
        setTitle(next.getTitle());
        setContentPane(next.getContentPane());
        next.host = this;
        revalidate();
        repaint();
    }

    /** Called by subclasses after they have put their components into the body. */
    protected final void finishLayout() {
        Theme.apply(body);
        body.setOpaque(false);
    }

    /** Sidebar: brand, Dashboard, the screens allowed for the user, and the user / logout at the bottom. */
    private void buildSidebar(String current) {
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Theme.BAR);
        sidebar.setPreferredSize(new Dimension(236, 10));
        sidebar.setBorder(new EmptyBorder(26, 14, 18, 14));
        JLabel brand = new JLabel("Eco-Drive");
        brand.setFont(new Font("SansSerif", Font.BOLD, 24));
        brand.setForeground(Theme.CREAM);
        JLabel tag = new JLabel("Community Platform");
        tag.setFont(new Font("SansSerif", Font.PLAIN, 12));
        tag.setForeground(Theme.SAND);
        JLabel menu = new JLabel("MENU");
        menu.setFont(new Font("SansSerif", Font.BOLD, 11));
        menu.setForeground(Theme.SAND);
        brand.setAlignmentX(0f); tag.setAlignmentX(0f); menu.setAlignmentX(0f);
        sidebar.add(brand);
        sidebar.add(tag);
        sidebar.add(Box.createVerticalStrut(26));
        sidebar.add(menu);
        sidebar.add(Box.createVerticalStrut(6));
        addNavEntry("Dashboard", "Dashboard".equals(current), "Home", () -> Navigator.dashboard(this));   // DEFINED IN: controller/Navigator.java -> Navigator.dashboard()
        for (ScreenSpec uc : nav.model().screens()) {   // DEFINED IN: controller/DashboardController.java -> DashboardController.model()
            if (!nav.canOpen(uc)) continue;   // DEFINED IN: controller/DashboardController.java -> DashboardController.canOpen()
            addNavEntry(uc.name, uc.name.equals(current), nav.tooltip(uc), () -> nav.open(this, uc));   // DEFINED IN: controller/DashboardController.java -> DashboardController.tooltip(); controller/DashboardController.java -> DashboardController.open()
        }
        sidebar.add(Box.createVerticalGlue());
        User u = Session.current;
        JLabel who = new JLabel(u == null ? "Guest" : u.name);
        who.setFont(new Font("SansSerif", Font.BOLD, 14));
        who.setForeground(Theme.CREAM);
        JLabel role = new JLabel(u == null ? "" : u.role);
        role.setFont(new Font("SansSerif", Font.PLAIN, 12));
        role.setForeground(Theme.SAND);
        who.setAlignmentX(0f); role.setAlignmentX(0f);
        JButton logout = new JButton("Logout");
        logout.addActionListener(e -> {
            Session.current = null;
            Navigator.welcome(this);   // DEFINED IN: controller/Navigator.java -> Navigator.welcome()
        });
        Theme.side(logout, false);
        Theme.apply(logout);
        logout.setAlignmentX(0f);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        sidebar.add(who);
        sidebar.add(role);
        sidebar.add(Box.createVerticalStrut(10));
        sidebar.add(logout);
    }

    private void addNavEntry(String text, boolean selected, String tip, Runnable action) {
        JButton b = new JButton(text);
        b.setToolTipText(tip);
        Theme.side(b, selected);
        Theme.apply(b);
        b.setAlignmentX(0f);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        b.addActionListener(e -> { if (!selected) action.run(); });
        sidebar.add(b);
        sidebar.add(Box.createVerticalStrut(4));
    }

    // ===================================================================== STYLING
    private void styleFrame() {
        Theme.title(lblHeading);
        Theme.note(lblSub);
        Theme.apply(lblHeading);
        Theme.apply(lblSub);
        body.setOpaque(false);
    }
}
