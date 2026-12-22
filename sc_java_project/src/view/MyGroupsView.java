package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import controller.JoinGroupController;
import model.Groups.Group;
import model.Result;

/** My Groups (Group / Team Member): the joined groups; the selected one becomes the active group of all other tabs. */
public class MyGroupsView extends FunctionPanel {
    private final JoinGroupController.MyGroupsController controller = new JoinGroupController.MyGroupsController();
    private final DefaultTableModel tableModel = new DefaultTableModel(new String[]{"Group ID", "Group", "Area", "Leader", "Members", "Events", "Active"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final JLabel lblActive = new JLabel(), lblHint = InputKit.hintLabel();
    private final JButton btnSelect = new JButton("Set as active group");
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private List<Group> shown = new ArrayList<>();

    public MyGroupsView() {
        super("The groups you belong to (all in your area). The active group is pre-selected in the other tabs");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new TitledBorder("Joined groups"));
        buttons.add(btnSelect);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        body.add(lblActive, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);
        table.getSelectionModel().addListSelectionListener(e -> update());
        btnSelect.addActionListener(e -> select());
        applyStyle();
        if (!controller.allowed()) {   // DEFINED IN: controller/JoinGroupController.java -> MyGroupsController.allowed()
            btnSelect.setEnabled(false);
            Theme.setHint(lblHint, "Only Group Members and Team Members have joined groups.", false);
        } else load();
    }

    private void load() {
        shown = controller.joined();   // DEFINED IN: controller/JoinGroupController.java -> MyGroupsController.joined()
        Group active = controller.active();   // DEFINED IN: controller/JoinGroupController.java -> MyGroupsController.active()
        tableModel.setRowCount(0);
        for (Group g : shown) {
            tableModel.addRow(new Object[]{g.groupID, g.groupName, g.area == null ? "-" : g.area.areaName, g.leader == null ? "-" : g.leader.name,
                    g.members.size(), g.events.size(), g == active ? "Active" : ""});
        }
        lblActive.setText("Active group: " + (active == null ? "none" : active.groupName));
        update();
    }

    private Group selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : shown.get(table.convertRowIndexToModel(row));
    }

    private void update() {
        Group g = selected();
        boolean can = g != null && g != controller.active();
        btnSelect.setEnabled(can);
        Theme.setHint(lblHint, g == null ? "Next: select one of your groups." : can ? "Ready: click 'Set as active group'." : "This is already your active group.", can || g != null);
    }

    private void select() {
        Result res = controller.select(selected());   // DEFINED IN: controller/JoinGroupController.java -> MyGroupsController.select()
        JOptionPane.showMessageDialog(this, res.message, res.ok ? "Active Group Changed" : "Not Changed", res.ok ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
        if (res.ok) { changed(); load(); }
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.primary(btnSelect);
        Theme.title(lblActive);
        lblActive.setFont(Theme.BOLD);
        Theme.note(lblHint);
        finishLayout();
    }
}
