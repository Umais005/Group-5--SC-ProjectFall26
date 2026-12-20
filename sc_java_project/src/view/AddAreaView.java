package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import controller.GroupAdministrationController.AddAreaController;
import model.Groups.Area;
import model.Result;
import model.Rules;

/** Add Area. */
public class AddAreaView extends FunctionPanel {
    private final AddAreaController controller = new AddAreaController();
    private final JPanel form = new JPanel(new GridBagLayout()), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final JTextField txtName = InputKit.field(28, 30, Rules.TITLE_TYPING), txtLocation = InputKit.field(28, 60, Rules.LINE_TYPING);
    private final JLabel lblHint = InputKit.hintLabel();
    private final JButton btnAdd = new JButton("Add neighborhood");
    private final DefaultTableModel areas = new DefaultTableModel(new String[]{"Area ID", "Neighborhood", "Location", "Active groups"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JScrollPane areaScroll = new JScrollPane(new JTable(areas));

    public AddAreaView() {
        super("Add a neighborhood so that residents and groups can be registered in it");
        form.setBorder(new TitledBorder("New neighborhood"));
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(form, g, r++, "Neighborhood name* (e.g. Sector F-8):", txtName);
        InputKit.addRow(form, g, r++, "Location* (5-60 characters):", txtLocation);
        areaScroll.setBorder(new TitledBorder("Existing neighborhoods"));
        areaScroll.setPreferredSize(new Dimension(300, 170));
        buttons.add(btnAdd);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        body.add(form, BorderLayout.NORTH);
        body.add(areaScroll, BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        InputKit.onChange(txtName, this::update);
        InputKit.onChange(txtLocation, this::update);
        btnAdd.addActionListener(e -> add());
        applyStyle();
        loadAreas();
        update();
    }

    private void loadAreas() {
        areas.setRowCount(0);
        for (Area a : controller.areas()) areas.addRow(new Object[]{a.areaID, a.areaName, a.areaLocation, a.activeGroups().size()});   // DEFINED IN: controller/GroupAdministrationController.java -> AddAreaController.areas()
    }

    private void update() {
        String hint = controller.check(txtName.getText(), txtLocation.getText());   // DEFINED IN: controller/GroupAdministrationController.java -> AddAreaController.check()
        InputKit.setEnabledDeep(form, controller.allowed());   // DEFINED IN: controller/GroupAdministrationController.java -> AddAreaController.allowed()
        btnAdd.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Add neighborhood'." : hint, hint == null);
    }

    private void add() {
        Result res = controller.add(txtName.getText(), txtLocation.getText());   // DEFINED IN: controller/GroupAdministrationController.java -> AddAreaController.add()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Could Not Add", JOptionPane.ERROR_MESSAGE);
            return;
        }
        txtName.setText("");
        txtLocation.setText("");
        loadAreas();
        changed();
        update();
        JOptionPane.showMessageDialog(this, res.message, "Neighborhood Added", JOptionPane.INFORMATION_MESSAGE);
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblHint);
        Theme.primary(btnAdd);
        finishLayout();
    }
}

