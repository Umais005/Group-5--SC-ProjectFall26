package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import controller.ViewPastGroupsController;
import model.Groups.Area;
import model.Groups.Group;

/** View Past Groups: history of retired groups. */
public class ViewPastGroupsView extends FunctionPanel {
    private final ViewPastGroupsController controller = new ViewPastGroupsController();
    private final JComboBox<Object> comboArea = new JComboBox<>();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Group ID", "Group", "Area", "Leader", "Established", "Retired", "Members", "Events", "Validated Events", "Final Score"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final JTextArea txtDetail = new JTextArea(8, 60);
    private final JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 5));
    private final JLabel lblHint = InputKit.hintLabel();
    private List<Group> shown = new ArrayList<>();

    public ViewPastGroupsView() {
        super("Groups that have been retired - for every registered user");
        comboArea.addItem("All");
        for (Area a : controller.areas()) comboArea.addItem(a);   // DEFINED IN: controller/ViewPastGroupsController.java -> ViewPastGroupsController.areas()
        filters.setBorder(new TitledBorder("Filter"));
        filters.add(new JLabel("Area:"));
        filters.add(comboArea);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        txtDetail.setEditable(false);
        txtDetail.setLineWrap(true);
        txtDetail.setWrapStyleWord(true);
        JScrollPane detail = new JScrollPane(txtDetail);
        detail.setBorder(new TitledBorder("Group details"));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(table), detail);
        split.setResizeWeight(0.6);
        body.add(filters, BorderLayout.NORTH);
        body.add(split, BorderLayout.CENTER);
        body.add(lblHint, BorderLayout.SOUTH);

        comboArea.addActionListener(e -> load());
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showDetail(); });
        applyStyle();
        if (!controller.allowed()) Theme.setHint(lblHint, "Please log in to see the history.", false);   // DEFINED IN: controller/ViewPastGroupsController.java -> ViewPastGroupsController.allowed()
        else load();
    }

    private void load() {
        Object a = comboArea.getSelectedItem();
        shown = controller.filter(a instanceof Area ? (Area) a : null);   // DEFINED IN: controller/ViewPastGroupsController.java -> ViewPastGroupsController.filter()
        tableModel.setRowCount(0);
        txtDetail.setText("");
        for (Group g : shown) {
            tableModel.addRow(new Object[]{g.groupID, g.groupName, g.area == null ? "-" : g.area.areaName, controller.leaderOf(g),   // DEFINED IN: controller/ViewPastGroupsController.java -> ViewPastGroupsController.leaderOf()
                    g.createdDate, g.retiredDate, g.membersAtRetirement, g.events.size(), controller.validatedEvents(g), g.getScore()});   // DEFINED IN: controller/ViewPastGroupsController.java -> ViewPastGroupsController.validatedEvents()
        }
        Theme.setHint(lblHint, shown.isEmpty() ? "No retired groups match the filter." : shown.size() + " retired group(s). Select one to see its details.", !shown.isEmpty());
    }

    private void showDetail() {
        int row = table.getSelectedRow();
        if (row < 0) { txtDetail.setText(""); return; }
        Object id = tableModel.getValueAt(table.convertRowIndexToModel(row), 0);
        for (Group g : shown) if (g.groupID.equals(id)) { txtDetail.setText(controller.detail(g)); txtDetail.setCaretPosition(0); return; }   // DEFINED IN: controller/ViewPastGroupsController.java -> ViewPastGroupsController.detail()
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblHint);
        finishLayout();
    }
}

