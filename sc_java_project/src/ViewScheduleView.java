import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** View event schedule. */
public class ViewScheduleView extends ScreenFrame {
    private final ViewScheduleController controller = new ViewScheduleController();
    private final JPanel top = new JPanel(new GridBagLayout());
    private final JTextField txtUser = InputKit.readOnly(30);
    private final JComboBox<Group> comboGroup = new JComboBox<>();
    private final JComboBox<Event> comboEvent = new JComboBox<>();
    private final JButton btnView = new JButton("View event schedule");
    private final JLabel lblStatus = InputKit.hintLabel();
    private final DefaultTableModel schedModel = new DefaultTableModel(new String[]{"Date", "Time", "Activity", "Description"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(schedModel);
    private final JScrollPane tableScroll = new JScrollPane(table);

    public ViewScheduleView() {
        super("View event schedule", "Pick your group and an event - nothing needs to be typed");
        top.setBorder(new TitledBorder("Choose the schedule"));
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(top, g, r++, "Logged in as [system retrieved]:", txtUser);
        InputKit.addRow(top, g, r++, "1. Open group*:", comboGroup);
        InputKit.addRow(top, g, r++, "2. Select event*:", comboEvent);
        JPanel bp = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bp.add(btnView);
        InputKit.addRow(top, g, r++, "3.", bp);
        body.add(top, BorderLayout.NORTH);
        body.add(tableScroll, BorderLayout.CENTER);
        body.add(lblStatus, BorderLayout.SOUTH);

        comboRenderer();
        comboGroup.addActionListener(e -> {
            comboEvent.removeAllItems();
            Group grp = (Group) comboGroup.getSelectedItem();
            if (grp != null) for (Event ev : controller.model().eventsOf(grp)) comboEvent.addItem(ev);
            schedModel.setRowCount(0);
            update();
        });
        comboEvent.addActionListener(e -> {
            schedModel.setRowCount(0);
            lblStatus.setText(" ");
            update();
        });
        btnView.addActionListener(e -> showSchedule());
        load();
        applyStyle();
    }

    private void comboRenderer() {
        comboEvent.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean focus) {
                String text = "";
                if (value instanceof Event) {
                    Event ev = (Event) value;
                    text = ev.eventName + " (" + ev.eventDate + ", " + ev.eventStatus + ")";
                }
                return super.getListCellRendererComponent(list, text, index, sel, focus);
            }
        });
    }

    private void load() {
        User u = Session.current;
        txtUser.setText(u.name + " - " + u.role);
        for (Group g : controller.model().groupsOf(u)) comboGroup.addItem(g);
        boolean ok = controller.allowed();
        comboGroup.setEnabled(ok);
        comboEvent.setEnabled(ok);
        if (!ok) Theme.setHint(lblStatus, controller.blockedMessage(), false);
        update();
    }

    private void update() {
        btnView.setEnabled(controller.allowed() && comboGroup.getSelectedItem() != null && comboEvent.getSelectedItem() != null);
    }

    @SuppressWarnings("unchecked")
    private void showSchedule() {
        schedModel.setRowCount(0);
        Result res = controller.view((Group) comboGroup.getSelectedItem(), (Event) comboEvent.getSelectedItem());
        if (!res.ok) {
            Theme.setHint(lblStatus, res.message, false);
            JOptionPane.showMessageDialog(this, res.message, "Schedule Not Available", JOptionPane.WARNING_MESSAGE);
            return;
        }
        DateTimeFormatter df = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        for (Schedule s : (List<Schedule>) res.data) {
            schedModel.addRow(new Object[]{s.scheduleDate.format(df), s.scheduleTime.toString(), s.activity, s.description});
        }
        Theme.setHint(lblStatus, res.message, true);
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblStatus);
        finishLayout();
    }
}
