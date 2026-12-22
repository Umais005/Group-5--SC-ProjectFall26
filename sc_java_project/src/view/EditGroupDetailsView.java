package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import controller.GroupManagementController.EditGroupDetailsController;
import model.Groups.Group;
import model.Result;
import model.Rules;

/** Edit Group Details. */
public class EditGroupDetailsView extends FunctionPanel {
    private final EditGroupDetailsController controller = new EditGroupDetailsController();
    private final JPanel form = new JPanel(new GridBagLayout()), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final JTextField txtId = InputKit.readOnly(28), txtArea = InputKit.readOnly(28), txtStatus = InputKit.readOnly(28), txtName = InputKit.field(28, 50, Rules.TITLE_TYPING);
    private final JTextArea txtDesc = InputKit.area(4, 28, 300, Rules.TEXT_TYPING);
    private final JLabel lblName = InputKit.counter(txtName, 50), lblDesc = InputKit.counter(txtDesc, 300), lblHint = InputKit.hintLabel();
    private final JButton btnSave = new JButton("Save changes");

    public EditGroupDetailsView() {
        super("Change the name or the description of your group");
        Group g = controller.group();   // DEFINED IN: controller/GroupManagementController.java -> EditGroupDetailsController.group()
        if (g != null) {
            txtId.setText(String.valueOf(g.groupID));
            txtArea.setText(g.area.areaName);
            txtStatus.setText(g.groupStatus);
            txtName.setText(g.groupName);
            txtDesc.setText(g.description);
        }
        form.setBorder(new TitledBorder("Group details"));
        GridBagConstraints c = InputKit.gbc();
        int r = 0;
        JPanel namePanel = new JPanel(new BorderLayout(6, 0));
        namePanel.add(txtName, BorderLayout.CENTER);
        namePanel.add(lblName, BorderLayout.EAST);
        InputKit.addRow(form, c, r++, "Group ID [system retrieved]:", txtId);
        InputKit.addRow(form, c, r++, "Neighborhood [fixed]:", txtArea);
        InputKit.addRow(form, c, r++, "Status [system retrieved]:", txtStatus);
        InputKit.addRow(form, c, r++, "Group name*:", namePanel);
        InputKit.addRow(form, c, r++, "Description*:", new JScrollPane(txtDesc));
        InputKit.addRow(form, c, r++, "", lblDesc);
        buttons.add(btnSave);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        body.add(InputKit.topAnchored(form), BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        InputKit.onChange(txtName, this::update);
        InputKit.onChange(txtDesc, this::update);
        btnSave.addActionListener(e -> save());
        applyStyle();
        if (!controller.allowed()) {   // DEFINED IN: controller/GroupManagementController.java -> EditGroupDetailsController.allowed()
            InputKit.setEnabledDeep(form, false);
            btnSave.setEnabled(false);
            Theme.setHint(lblHint, controller.blockedMessage(), false);   // DEFINED IN: controller/GroupManagementController.java -> EditGroupDetailsController.blockedMessage()
        } else update();
    }

    private void update() {
        String hint = controller.check(txtName.getText(), txtDesc.getText());   // DEFINED IN: controller/GroupManagementController.java -> EditGroupDetailsController.check()
        btnSave.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Save changes'." : hint, hint == null);
    }

    private void save() {
        Result res = controller.save(txtName.getText(), txtDesc.getText());   // DEFINED IN: controller/GroupManagementController.java -> EditGroupDetailsController.save()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Save Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, res.message, "Group Updated", JOptionPane.INFORMATION_MESSAGE);
        changed();
        update();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblName);
        Theme.note(lblDesc);
        Theme.note(lblHint);
        Theme.primary(btnSave);
        finishLayout();
    }
}

