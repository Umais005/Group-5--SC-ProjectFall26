package view;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.geom.Path2D;

/**
 * All visual styling lives here (and at the end of each view file), never inside the layout code.
 * Earthy, warm palette: white, cream, woody brown and forest green. Main screens use a wood-brown sidebar
 * (see ScreenFrame); the welcome / login screens keep the hills artwork in the same colours.
 */
public final class Theme {
    public static final Color DARK = new Color(38, 78, 55), MID = new Color(58, 110, 76), LIGHT = new Color(128, 160, 112),
            PALE = new Color(232, 222, 200), EDGE = new Color(214, 200, 172), BAR = new Color(94, 66, 46),
            INK = new Color(66, 48, 38), WARN = new Color(166, 98, 28), BAD = new Color(160, 52, 40),
            FIELD_OFF = new Color(236, 230, 218), FIELD_RO = new Color(245, 240, 230),
            CREAM = new Color(250, 245, 234), SAND = new Color(222, 205, 175), WOOD_DARK = new Color(74, 52, 36);
    public static final Font BASE = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BOLD = new Font("SansSerif", Font.BOLD, 13);
    public static final Font NOTE = new Font("SansSerif", Font.ITALIC, 12);
    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 24);

    static {   // tab content must show the cream workspace, not the default light-blue Swing panel
        UIManager.put("TabbedPane.contentOpaque", Boolean.FALSE);
        UIManager.put("TabbedPane.contentAreaColor", CREAM);
        UIManager.put("TabbedPane.selected", CREAM);
        UIManager.put("TabbedPane.borderHightlightColor", EDGE);
        UIManager.put("TabbedPane.darkShadow", EDGE);
        UIManager.put("TabbedPane.light", EDGE);
        UIManager.put("TabbedPane.shadow", EDGE);
        UIManager.put("TabbedPane.focus", CREAM);
    }

    private Theme() { }

    // ------------------------------------------------------------------ variants
    public static void primary(AbstractButton b) { b.putClientProperty("variant", "primary"); }
    public static void danger(AbstractButton b) { b.putClientProperty("variant", "danger"); }
    public static void nav(AbstractButton b) { b.putClientProperty("variant", "nav"); }
    /** Sidebar entry; the selected one is drawn as a cream pill. */
    public static void side(AbstractButton b, boolean selected) { b.putClientProperty("variant", selected ? "sideOn" : "side"); }
    public static void big(AbstractButton b) { b.putClientProperty("variant", "tile"); }
    public static void title(JLabel l) { l.putClientProperty("variant", "title"); }
    public static void note(JLabel l) { l.putClientProperty("variant", "note"); }
    public static void value(JLabel l) { l.putClientProperty("variant", "value"); }

    /** Hint / status line: green when everything is fine, orange while something is still missing. */
    public static void setHint(JLabel label, String text, boolean ok) {
        label.setForeground(ok ? DARK : WARN);
        label.setText(text);
    }

    // ------------------------------------------------------------------ apply to a component tree
    public static void apply(Component c) {
        if (c instanceof JScrollPane) {
            JScrollPane sp = (JScrollPane) c;
            sp.setBorder(BorderFactory.createLineBorder(EDGE));
            sp.getViewport().setBackground(Color.WHITE);
            if (sp.getViewport().getView() != null) apply(sp.getViewport().getView());
        } else if (c instanceof JButton) {
            styleButton((JButton) c);
        } else if (c instanceof JLabel) {
            styleLabel((JLabel) c);
        } else if (c instanceof JTextComponent) {
            styleText((JTextComponent) c);
        } else if (c instanceof JComboBox) {
            c.setFont(BASE);
            c.setBackground(Color.WHITE);
        } else if (c instanceof JSpinner) {
            JComponent ed = ((JSpinner) c).getEditor();
            if (ed instanceof JSpinner.DefaultEditor) styleText(((JSpinner.DefaultEditor) ed).getTextField());
        } else if (c instanceof JTable) {
            styleTable((JTable) c);
        } else if (c instanceof JToggleButton) {
            if (c instanceof JRadioButton || c instanceof JCheckBox) {
                JToggleButton t = (JToggleButton) c;
                t.setOpaque(false);
                t.setFont(BASE);
                t.setForeground(INK);
                t.setFocusPainted(false);
            }
        } else if (c instanceof JTabbedPane) {
            JTabbedPane tp = (JTabbedPane) c;
            tp.setFont(BOLD);
            tp.setForeground(DARK);
            tp.setOpaque(false);
            for (Component child : tp.getComponents()) apply(child);
        } else if (c instanceof JPanel) {
            JPanel p = (JPanel) c;
            p.setOpaque(false);
            Border b = p.getBorder();
            if (b instanceof TitledBorder) {
                TitledBorder tb = (TitledBorder) b;
                tb.setTitleFont(BOLD);
                tb.setTitleColor(DARK);
                tb.setBorder(BorderFactory.createLineBorder(EDGE));
            }
            for (Component child : p.getComponents()) apply(child);
        }
    }

    private static void styleLabel(JLabel l) {
        String v = (String) l.getClientProperty("variant");
        l.setOpaque(false);
        if ("title".equals(v)) {
            l.setFont(TITLE);
            l.setForeground(DARK);
        } else if ("note".equals(v)) {
            l.setFont(NOTE);
            l.setForeground(INK);
        } else if ("value".equals(v)) {
            l.setFont(BASE);
            l.setForeground(INK);
        } else {
            l.setFont(BOLD);
            l.setForeground(MID);
        }
    }

    private static void styleText(JTextComponent t) {
        t.setFont(BASE);
        t.setForeground(INK);
        t.setCaretColor(DARK);
        t.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EDGE, 1, true), BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        t.setDisabledTextColor(new Color(140, 128, 112));
        refreshTextColors(t);
        if (!Boolean.TRUE.equals(t.getClientProperty("themeListener"))) {
            t.putClientProperty("themeListener", Boolean.TRUE);
            t.addPropertyChangeListener(e -> {
                if ("enabled".equals(e.getPropertyName()) || "editable".equals(e.getPropertyName())) refreshTextColors(t);
            });
        }
    }

    private static void refreshTextColors(JTextComponent t) {
        t.setBackground(!t.isEnabled() ? FIELD_OFF : !t.isEditable() ? FIELD_RO : Color.WHITE);
    }

    private static void styleTable(JTable t) {
        t.setFont(BASE);
        t.setRowHeight(26);
        t.setForeground(INK);
        t.setGridColor(PALE);
        t.setSelectionBackground(PALE);
        t.setSelectionForeground(DARK);
        t.setFillsViewportHeight(true);
        JTableHeader h = t.getTableHeader();
        h.setFont(BOLD);
        h.setBackground(BAR);
        h.setForeground(Color.WHITE);
        h.setReorderingAllowed(false);
    }

    private static void styleButton(JButton b) {
        String v = (String) b.getClientProperty("variant");
        Color bg, fg = Color.WHITE;
        if ("primary".equals(v)) bg = MID;
        else if ("danger".equals(v)) bg = BAD;
        else if ("nav".equals(v)) bg = new Color(0, 0, 0, 0);
        else if ("tile".equals(v)) bg = MID;
        else if ("side".equals(v)) bg = new Color(0, 0, 0, 0);
        else if ("sideOn".equals(v)) { bg = CREAM; fg = DARK; }
        else {
            bg = PALE;
            fg = DARK;
        }
        b.setUI(new RoundButtonUI());
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont("tile".equals(v) ? new Font("SansSerif", Font.BOLD, 15) : BOLD);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        b.setBorder("tile".equals(v) ? BorderFactory.createEmptyBorder(16, 14, 16, 14) : BorderFactory.createEmptyBorder(8, 16, 8, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (v != null && v.startsWith("side")) {
            b.setForeground(fg.equals(Color.WHITE) ? CREAM : fg);
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        }
    }

    /** Flat rounded button that also looks right when disabled. */
    public static final class RoundButtonUI extends BasicButtonUI {
        @Override
        public void paint(Graphics g, JComponent c) {
            AbstractButton b = (AbstractButton) c;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg = b.getBackground();
            ButtonModel m = b.getModel();
            if (!b.isEnabled()) bg = new Color(222, 214, 198);
            else if (m.isPressed()) bg = bg.getAlpha() == 0 ? new Color(255, 255, 255, 70) : bg.darker();
            else if (m.isRollover()) bg = bg.getAlpha() == 0 ? new Color(255, 255, 255, 40) : (bg.equals(PALE) ? EDGE : LIGHT.darker());
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
            g2.dispose();
            super.paint(g, c);
        }

        @Override
        protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(b.getFont());
            g2.setColor(b.isEnabled() ? b.getForeground() : new Color(150, 140, 125));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, textRect.x, textRect.y + fm.getAscent());
        }
    }

    // ------------------------------------------------------------------ painted containers
    /** Gradient sky, sun and three green hills (same artwork as the login screen). */
    public static class Background extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, new Color(240, 228, 204), 0, h, new Color(252, 248, 238)));
            g2.fillRect(0, 0, w, h);
            g2.setColor(new Color(255, 236, 190, 200));
            g2.fillOval(w - 220, 110, 110, 110);
            hill(g2, w, h, 0.55, 80, new Color(196, 184, 150));
            hill(g2, w, h, 0.68, -60, new Color(132, 150, 104));
            hill(g2, w, h, 0.82, 50, new Color(58, 110, 76));
            g2.dispose();
        }

        private void hill(Graphics2D g2, int w, int h, double ratio, int offset, Color color) {
            Path2D path = new Path2D.Double();
            double base = h * ratio;
            path.moveTo(0, h);
            path.lineTo(0, base);
            path.curveTo(w * 0.33, base - offset, w * 0.66, base + offset, w, base - 20);
            path.lineTo(w, h);
            path.closePath();
            g2.setColor(color);
            g2.fill(path);
        }
    }

    /** Translucent white rounded card. */
    public static class Card extends JPanel {
        public Card() { setOpaque(false); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(255, 252, 245, 240));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 25, 25);
            g2.dispose();
        }
    }

    /** Dark green bar with the white logo tab, as in the template. */
    public static class HeaderBar extends JPanel {
        public static final int BAR_HEIGHT = 62;

        public HeaderBar() {
            setOpaque(false);
            setPreferredSize(new Dimension(100, 86));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(BAR);
            g2.fillRect(0, 0, getWidth(), BAR_HEIGHT);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(24, -30, 78, 116, 40, 40);
            logo(g2, 63, 44);
            g2.dispose();
        }

        private void logo(Graphics2D g2, int cx, int cy) {
            g2.setColor(MID);
            g2.setStroke(new BasicStroke(4f));
            g2.drawOval(cx - 19, cy - 19, 38, 38);
            g2.setStroke(new BasicStroke(1f));
            leaf(g2, cx - 2, cy + 11, -34, DARK);
            leaf(g2, cx + 1, cy + 11, 34, MID);
        }

        private void leaf(Graphics2D g2, int x, int y, int angle, Color color) {
            Graphics2D g = (Graphics2D) g2.create();
            g.translate(x, y);
            g.rotate(Math.toRadians(angle));
            Path2D p = new Path2D.Double();
            p.moveTo(0, 0);
            p.curveTo(-11, -9, -9, -24, 0, -28);
            p.curveTo(9, -24, 11, -9, 0, 0);
            g.setColor(color);
            g.fill(p);
            g.dispose();
        }
    }

    /** White rounded label used for the user name in the header. */
    public static class Pill extends JLabel {
        public Pill() {
            setOpaque(false);
            setFont(BOLD);
            setForeground(DARK);
            setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }
}

