package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import controller.GroupAdministrationController.LockInactiveGroupsController;
import model.Groups.Group;
import model.Result;
import model.Rules;

/** Lock Inactive Groups. */
public class LockInactiveGroupsView extends FunctionPanel {
    private final LockInactiveGroupsController controller = new LockInactiveGroupsController();
    private final JComboBox<Integer> comboDays = new JComboBox<>(LockInactiveGroupsController.LIMITS);
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Group ID", "Group", "Neighborhood", "Leader", "Members", "Last activity", "Days inactive"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JScrollPane tableScroll = new JScrollPane(table);
    private final JTextArea txtReason = InputKit.area(3, 40, 200, Rules.TEXT_TYPING);
    private final JLabel lblCount = InputKit.counter(txtReason, 200), lblHint = InputKit.hintLabel();
    private final JButton btnLock = new JButton("Lock selected groups");
    private final JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 5)), reasonPanel = new JPanel(new GridBagLayout()),
            south = new JPanel(new BorderLayout()), bp = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final List<Group> shown = new ArrayList<>();

    public LockInactiveGroupsView() {
        super("Lock active groups that have had no event for a long time");
        comboDays.setSelectedItem(30);
        filters.setBorder(new TitledBorder("Inactivity limit (selection only)"));
        filters.add(new JLabel("No activity for at least (days):"));
        filters.add(comboDays);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        tableScroll.setBorder(new TitledBorder("Inactive groups - select one or more"));
        tableScroll.setPreferredSize(new Dimension(300, 170));
        reasonPanel.setBorder(new TitledBorder("Lock"));
        GridBagConstraints g = InputKit.gbc();
        InputKit.addRow(reasonPanel, g, 0, "Reason* (10-200 characters):", new JScrollPane(txtReason));
        InputKit.addRow(reasonPanel, g, 1, "", lblCount);
        bp.add(btnLock);
        south.add(lblHint, BorderLayout.CENTER);
        south.add(bp, BorderLayout.EAST);
        JPanel centre = new JPanel(new BorderLayout(6, 6));
        centre.add(tableScroll, BorderLayout.CENTER);
        centre.add(reasonPanel, BorderLayout.SOUTH);
        body.add(filters, BorderLayout.NORTH);
        body.add(centre, BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        comboDays.addActionListener(e -> loadTable());
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) update(); });
        InputKit.onChange(txtReason, this::update);
        btnLock.addActionListener(e -> lock());
        applyStyle();
        loadTable();
    }

    private List<Group> selected() {
        List<Group> list = new ArrayList<>();
        for (int row : table.getSelectedRows()) if (row < shown.size()) list.add(shown.get(row));
        return list;
    }

    private void loadTable() {
        model.setRowCount(0);
        shown.clear();
        Integer days = (Integer) comboDays.getSelectedItem();
        if (days != null) {
            for (Group g : controller.inactive(days)) {   // DEFINED IN: controller/GroupAdministrationController.java -> LockInactiveGroupsController.inactive()
                shown.add(g);
                model.addRow(new Object[]{g.groupID, g.groupName, g.area.areaName, g.leader == null ? "-" : g.leader.name,
                        g.members.size(), g.lastActivityDate(), controller.daysInactive(g)});   // DEFINED IN: controller/GroupAdministrationController.java -> LockInactiveGroupsController.daysInactive()
            }
        }
        update();
    }

    private void update() {
        boolean ok = controller.allowed();   // DEFINED IN: controller/GroupAdministrationController.java -> LockInactiveGroupsController.allowed()
        String hint = controller.check(selected(), txtReason.getText());   // DEFINED IN: controller/GroupAdministrationController.java -> LockInactiveGroupsController.check()
        if (ok && shown.isEmpty()) hint = "No active group has been inactive for that long.";
        btnLock.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Lock selected groups'." : hint, hint == null);
    }

    private void lock() {
        List<Group> sel = selected();
        int ok = JOptionPane.showConfirmDialog(this, "Lock " + sel.size() + " group(s)?", "Confirm Lock", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        Result res = controller.lock(sel, txtReason.getText());   // DEFINED IN: controller/GroupAdministrationController.java -> LockInactiveGroupsController.lock()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Lock Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        txtReason.setText("");
        loadTable();
        changed();
        JOptionPane.showMessageDialog(this, res.message, "Groups Locked", JOptionPane.INFORMATION_MESSAGE);
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblCount);
        Theme.note(lblHint);
        Theme.danger(btnLock);
        finishLayout();
    }
}

