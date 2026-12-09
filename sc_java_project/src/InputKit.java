import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.regex.Pattern;

/** Layout and input helpers shared by the views (no colours or fonts here - see Theme). */
final class InputKit {
    private InputKit() { }

    /** Rejects any edit that would leave the field with text that can never become valid. */
    static final class RegexFilter extends DocumentFilter {
        private final Pattern typing;
        private final int max;

        RegexFilter(Pattern typing, int max) {
            this.typing = typing;
            this.max = max;
        }

        private boolean accepts(String next) {
            return next.length() <= max && typing.matcher(next).matches();
        }

        @Override
        public void insertString(FilterBypass fb, int off, String s, AttributeSet a) throws BadLocationException {
            replace(fb, off, 0, s, a);
        }

        @Override
        public void replace(FilterBypass fb, int off, int len, String s, AttributeSet a) throws BadLocationException {
            String cur = fb.getDocument().getText(0, fb.getDocument().getLength());
            String ins = s == null ? "" : s;
            String next = cur.substring(0, off) + ins + cur.substring(off + len);
            if (accepts(next)) super.replace(fb, off, len, ins, a);
            else Toolkit.getDefaultToolkit().beep();
        }

        @Override
        public void remove(FilterBypass fb, int off, int len) throws BadLocationException {
            String cur = fb.getDocument().getText(0, fb.getDocument().getLength());
            String next = cur.substring(0, off) + cur.substring(off + len);
            if (accepts(next)) super.remove(fb, off, len);
            else Toolkit.getDefaultToolkit().beep();
        }
    }

    static JTextField field(int columns, int max, Pattern typing) {
        JTextField f = new JTextField(columns);
        ((AbstractDocument) f.getDocument()).setDocumentFilter(new RegexFilter(typing, max));
        return f;
    }

    static JPasswordField password(int columns, int max) {
        JPasswordField f = new JPasswordField(columns);
        ((AbstractDocument) f.getDocument()).setDocumentFilter(new RegexFilter(Rules.PASSWORD_TYPING, max));
        return f;
    }

    static JTextArea area(int rows, int columns, int max, Pattern typing) {
        JTextArea a = new JTextArea(rows, columns);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        ((AbstractDocument) a.getDocument()).setDocumentFilter(new RegexFilter(typing, max));
        return a;
    }

    static JTextField readOnly(int columns) {
        JTextField f = new JTextField(columns);
        f.setEditable(false);
        return f;
    }

    /** "n / max" label that follows the text component. */
    static JLabel counter(JTextComponent c, int max) {
        JLabel l = new JLabel("0 / " + max);
        onChange(c, () -> l.setText(c.getText().length() + " / " + max));
        return l;
    }

    static void onChange(JTextComponent c, Runnable r) {
        c.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { r.run(); }
            @Override public void removeUpdate(DocumentEvent e) { r.run(); }
            @Override public void changedUpdate(DocumentEvent e) { r.run(); }
        });
    }

    static JLabel hintLabel() { return new JLabel(" "); }

    static GridBagConstraints gbc() {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 6, 5, 6);
        g.anchor = GridBagConstraints.NORTHWEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        return g;
    }

    static void addRow(JPanel form, GridBagConstraints g, int row, String label, JComponent comp) {
        g.gridy = row;
        g.gridx = 0;
        g.weightx = 0.32;
        form.add(new JLabel(label), g);
        g.gridx = 1;
        g.weightx = 0.68;
        form.add(comp, g);
    }

    /** Keeps a form at its natural height at the top of the available space. */
    static JPanel topAnchored(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.add(c, BorderLayout.NORTH);
        return p;
    }

    static void setEnabledDeep(Component c, boolean on) {
        c.setEnabled(on);
        if (c instanceof Container && !(c instanceof JComboBox) && !(c instanceof JSpinner)) {
            for (Component k : ((Container) c).getComponents()) setEnabledDeep(k, on);
        }
    }

    // ---- date spinner that can only hold dates inside [min, max] and cannot be typed into ----
    static void bindDate(JSpinner sp, LocalDate min, LocalDate max, LocalDate init) {
        SpinnerDateModel m = new SpinnerDateModel(toDate(init), toDate(min), toDate(max), Calendar.DAY_OF_MONTH);
        sp.setModel(m);
        JSpinner.DateEditor ed = new JSpinner.DateEditor(sp, "dd/MM/yyyy");
        sp.setEditor(ed);
        ed.getTextField().setEditable(false);
    }

    static Date toDate(LocalDate d) {
        return Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    static LocalDate toLocalDate(Date d) {
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
