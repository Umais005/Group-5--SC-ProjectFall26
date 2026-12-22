package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import controller.EventScheduleController.CreateScheduleController;
import model.Events.Event;
import model.Events.Schedule;
import model.Result;
import model.Rules;
import model.Support.Session;
import model.Users.GroupLeader;

/** Create a Schedule for event. */
public class CreateScheduleView extends FunctionPanel {
    private final CreateScheduleController controller = new CreateScheduleController();
    private final JPanel form = new JPanel(new GridBagLayout());
    private final JTextField txtLeader = InputKit.readOnly(28);
    private final JComboBox<Event> comboEvent = new JComboBox<>();
    private final JSpinner spDate = new JSpinner();
    private final JComboBox<Integer> comboHour = new JComboBox<>(), comboMinute = new JComboBox<>();
    private final JTextField txtActivity = InputKit.field(28, 50, Rules.LINE_TYPING);
    private final JLabel lblActivity = InputKit.counter(txtActivity, 50);
    private final JTextArea txtDesc = InputKit.area(3, 28, 200, Rules.TEXT_TYPING);
    private final JLabel lblDesc = InputKit.counter(txtDesc, 200);
    private final DefaultTableModel existing = new DefaultTableModel(new String[]{"Date", "Time", "Activity"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(existing);
    private final JScrollPane tableScroll = new JScrollPane(table);
    private final JLabel lblHint = InputKit.hintLabel();
    private final JButton btnCreate = new JButton("Create schedule"), btnClear = new JButton("Clear");
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT)), timePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));

    public CreateScheduleView() {
        super("Add a dated and timed activity to an event framework - members are alerted");
        for (int h = 0; h <= 23; h++) comboHour.addItem(h);
        for (int m = 0; m < 60; m++) comboMinute.addItem(m);
        comboHour.setSelectedIndex(-1);
        comboMinute.setSelectedIndex(-1);
        comboHour.setRenderer(zeroPadded());
        comboMinute.setRenderer(zeroPadded());
        timePanel.add(comboHour);
        timePanel.add(new JLabel(":"));
        timePanel.add(comboMinute);
        tableScroll.setBorder(new TitledBorder("Schedule entries already in this event"));
        tableScroll.setPreferredSize(new Dimension(300, 110));

        form.setBorder(new TitledBorder("Schedule details"));
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(form, g, r++, "Group Leader [system retrieved]:", txtLeader);
        InputKit.addRow(form, g, r++, "Event framework*:", comboEvent);
        InputKit.addRow(form, g, r++, "Date* (today to event date):", spDate);
        InputKit.addRow(form, g, r++, "Start time* (HH:MM):", timePanel);
        InputKit.addRow(form, g, r++, "Activity*:", pair(txtActivity, lblActivity));
        InputKit.addRow(form, g, r++, "Description*:", new JScrollPane(txtDesc));
        InputKit.addRow(form, g, r++, "", lblDesc);
        buttons.add(btnClear);
        buttons.add(btnCreate);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        body.add(InputKit.topAnchored(form), BorderLayout.NORTH);
        body.add(tableScroll, BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        comboEvent.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean focus) {
                String t = value instanceof Event ? ((Event) value).eventName + " (" + ((Event) value).eventDate + ")" : "";
                return super.getListCellRendererComponent(list, t, index, sel, focus);
            }
        });
        wire();
        load();
        applyStyle();
    }

    private JPanel pair(JComponent main, JComponent side) {
        JPanel p = new JPanel(new BorderLayout(6, 0));
        p.add(main, BorderLayout.CENTER);
        p.add(side, BorderLayout.EAST);
        return p;
    }

    private ListCellRenderer<Object> zeroPadded() {
        return new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean focus) {
                String t = value == null ? "" : String.format("%02d", (Integer) value);
                return super.getListCellRendererComponent(list, t, index, sel, focus);
            }
        };
    }

    private void wire() {
        comboEvent.addActionListener(e -> {
            Event ev = (Event) comboEvent.getSelectedItem();
            if (ev != null) {
                LocalDate min = LocalDate.now();
                InputKit.bindDate(spDate, min, ev.eventDate, ev.eventDate);
            }
            fillExisting();
            update();
        });
        comboHour.addActionListener(e -> update());
        comboMinute.addActionListener(e -> update());
        InputKit.onChange(txtActivity, this::update);
        InputKit.onChange(txtDesc, this::update);
        spDate.addChangeListener(e -> update());
        btnClear.addActionListener(e -> {
            txtActivity.setText("");
            txtDesc.setText("");
            comboHour.setSelectedIndex(-1);
            comboMinute.setSelectedIndex(-1);
        });
        btnCreate.addActionListener(e -> {
            Result res = controller.create(selectedEvent(), selectedDate(), (Integer) comboHour.getSelectedItem(),   // DEFINED IN: controller/EventScheduleController.java -> CreateScheduleController.create()
                    (Integer) comboMinute.getSelectedItem(), txtActivity.getText(), txtDesc.getText());
            if (!res.ok) {
                JOptionPane.showMessageDialog(this, res.message, "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            JOptionPane.showMessageDialog(this, res.message, "Success", JOptionPane.INFORMATION_MESSAGE);
            changed();
            btnClear.doClick();
            fillExisting();
        });
    }

    private Event selectedEvent() { return (Event) comboEvent.getSelectedItem(); }

    private LocalDate selectedDate() {
        Object v = spDate.getValue();
        return v instanceof Date ? InputKit.toLocalDate((Date) v) : null;
    }

    private void load() {
        boolean ok = controller.allowed();   // DEFINED IN: controller/EventScheduleController.java -> CreateScheduleController.allowed()
        txtLeader.setText(Session.current.name + " (ID " + Session.current.userID + ")");
        if (ok) for (Event e : controller.model().openEvents((GroupLeader) Session.current)) comboEvent.addItem(e);   // DEFINED IN: controller/EventScheduleController.java -> CreateScheduleController.model()
        for (Component c : form.getComponents()) if (c != txtLeader) InputKit.setEnabledDeep(c, ok);
        if (ok && comboEvent.getItemCount() == 0) Theme.setHint(lblHint, "Your group has no open event framework.", false);
        else update();
    }

    private void fillExisting() {
        existing.setRowCount(0);
        Event ev = selectedEvent();
        if (ev == null) return;
        DateTimeFormatter df = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        for (Schedule s : ev.getActiveSchedules()) existing.addRow(new Object[]{s.scheduleDate.format(df), s.scheduleTime, s.activity});
    }

    private void update() {
        String hint = controller.check(selectedEvent(), selectedDate(), (Integer) comboHour.getSelectedItem(),   // DEFINED IN: controller/EventScheduleController.java -> CreateScheduleController.check()
                (Integer) comboMinute.getSelectedItem(), txtActivity.getText(), txtDesc.getText());
        btnCreate.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "All inputs are valid. Click 'Create schedule'." : hint, hint == null);
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblActivity);
        Theme.note(lblDesc);
        Theme.note(lblHint);
        Theme.primary(btnCreate);
        finishLayout();
    }
}

