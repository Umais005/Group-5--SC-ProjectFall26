import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Common window settings for every screen. */
abstract class BaseFrame extends JFrame {
    BaseFrame(String title) {
        super("Eco-Drive - " + title);
        setSize(1040, 720);
        setMinimumSize(new Dimension(860, 620));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
    }
}

/** Small centred card on the landscape background: welcome, login and sign up screens. */
class CardFrame extends BaseFrame {
    protected final JPanel card = new Theme.Card();

    CardFrame(String title, int cardWidth, int cardHeight) {
        super(title);
        Theme.Background bg = new Theme.Background();
        bg.setLayout(new GridBagLayout());
        setContentPane(bg);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(28, 45, 28, 45));
        card.setPreferredSize(new Dimension(cardWidth, cardHeight));
        bg.add(card);
    }
}

/** Standard working screen: dark green header with navigation, big card holding the screen body. */
abstract class ScreenFrame extends BaseFrame {
    /** Subclasses put their layout into this panel. */
    protected final JPanel body = new JPanel(new BorderLayout(8, 8));
    private final JLabel lblHeading = new JLabel(), lblSub = new JLabel(), lblBrand = new JLabel("Eco-Drive Platform");
    private final Theme.Pill pill = new Theme.Pill();
    private final JButton btnHome = new JButton("Dashboard"), btnLogout = new JButton("Logout");
    private final JPanel navPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
    private final JPanel headerRow = new JPanel(new BorderLayout());

    ScreenFrame(String title, String subtitle) {
        super(title);
        Theme.Background bg = new Theme.Background();
        bg.setLayout(new BorderLayout());
        setContentPane(bg);

        Theme.HeaderBar header = new Theme.HeaderBar();
        header.setLayout(new BorderLayout());
        headerRow.setBorder(new EmptyBorder(0, 120, 24, 16));
        headerRow.add(lblBrand, BorderLayout.WEST);
        User u = Session.current;
        pill.setText(u == null ? "Guest" : u.name + "  |  " + u.role);
        navPanel.add(btnHome);
        navPanel.add(btnLogout);
        navPanel.add(pill);
        headerRow.add(navPanel, BorderLayout.EAST);
        header.add(headerRow, BorderLayout.CENTER);
        bg.add(header, BorderLayout.NORTH);

        JPanel card = new Theme.Card();
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(18, 26, 18, 26));
        JPanel titles = new JPanel(new GridLayout(2, 1));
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

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(new EmptyBorder(6, 24, 26, 24));
        wrap.add(card, BorderLayout.CENTER);
        bg.add(wrap, BorderLayout.CENTER);

        btnHome.addActionListener(e -> Navigator.dashboard(this));
        btnLogout.addActionListener(e -> {
            Session.current = null;
            Navigator.welcome(this);
        });
        styleFrame();
    }

    /** Called by subclasses after they have put their components into the body. */
    protected final void finishLayout() {
        Theme.apply(body);
        body.setOpaque(false);
    }

    // ===================================================================== STYLING
    private void styleFrame() {
        Theme.title(lblHeading);
        Theme.note(lblSub);
        lblBrand.setFont(new Font("SansSerif", Font.BOLD, 20));
        lblBrand.setForeground(Color.WHITE);
        Theme.nav(btnHome);
        Theme.nav(btnLogout);
        headerRow.setOpaque(false);
        navPanel.setOpaque(false);
        Theme.apply(navPanel);
        Theme.apply(lblHeading);
        Theme.apply(lblSub);
        body.setOpaque(false);
    }
}
