package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import controller.LeaderBoardController;
import model.Groups.LeaderboardEntry;
import model.Result;
import model.Support.Access;
import model.Support.Session;
import model.Users.GroupMember;
import model.Users.User;

/** View leader board. */
public class LeaderBoardView extends FunctionPanel {
    private final LeaderBoardController controller = new LeaderBoardController();
    private final JComboBox<String> comboArea = new JComboBox<>(), comboType = new JComboBox<>();
    private final JButton btnRefresh = new JButton("Refresh Leaderboard");
    private final JLabel lblStanding = InputKit.hintLabel();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Rank", "Group ID", "Group Name", "Neighborhood", "Validated Events", "Score"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final JScrollPane tableScroll = new JScrollPane(table);
    private final JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 5));

    public LeaderBoardView() {
        super("See where your group stands - choose the filters from the lists");
        for (String s : controller.model().areaNames()) comboArea.addItem(s);   // DEFINED IN: controller/LeaderBoardController.java -> LeaderBoardController.model()
        for (String s : controller.model().eventTypes()) comboType.addItem(s);   // DEFINED IN: controller/LeaderBoardController.java -> LeaderBoardController.model()
        User u = Session.current;
        if (Access.inGroup(u)) comboArea.setSelectedItem(((GroupMember) u).group.area.areaName);
        filters.setBorder(new TitledBorder("Filters (selection only)"));
        filters.add(new JLabel("Neighborhood:"));
        filters.add(comboArea);
        filters.add(new JLabel("Event type:"));
        filters.add(comboType);
        filters.add(btnRefresh);
        boolean ok = controller.allowed();   // DEFINED IN: controller/LeaderBoardController.java -> LeaderBoardController.allowed()
        comboArea.setEnabled(ok);
        comboType.setEnabled(ok);
        btnRefresh.setEnabled(ok);
        body.add(filters, BorderLayout.NORTH);
        body.add(tableScroll, BorderLayout.CENTER);
        body.add(lblStanding, BorderLayout.SOUTH);
        comboArea.addActionListener(e -> reload());
        comboType.addActionListener(e -> reload());
        btnRefresh.addActionListener(e -> reload());
        applyStyle();
        if (ok) reload();
        else Theme.setHint(lblStanding, controller.blockedMessage(), false);   // DEFINED IN: controller/LeaderBoardController.java -> LeaderBoardController.blockedMessage()
    }

    @SuppressWarnings("unchecked")
    private void reload() {
        tableModel.setRowCount(0);
        if (comboArea.getSelectedItem() == null || comboType.getSelectedItem() == null) return;
        Result res = controller.load((String) comboArea.getSelectedItem(), (String) comboType.getSelectedItem());   // DEFINED IN: controller/LeaderBoardController.java -> LeaderBoardController.load()
        if (!res.ok) {
            Theme.setHint(lblStanding, res.message, false);
            JOptionPane.showMessageDialog(this, res.message, "Leader Board Unavailable", JOptionPane.ERROR_MESSAGE);
            return;
        }
        for (LeaderboardEntry e : (List<LeaderboardEntry>) res.data) {
            tableModel.addRow(new Object[]{e.rank, e.group.groupID, e.group.groupName, e.group.area.areaName, e.validatedEvents, e.score});
        }
        Theme.setHint(lblStanding, res.message, true);
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblStanding);
        finishLayout();
    }
}

