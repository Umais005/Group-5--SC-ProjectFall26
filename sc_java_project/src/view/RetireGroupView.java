package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import controller.GroupManagementController.RetireGroupController;
import model.Result;
import model.Rules;

/** Retire Group. */
public class RetireGroupView extends FunctionPanel {
    private final RetireGroupController controller = new RetireGroupController();
    private final JPanel form = new JPanel(new GridBagLayout()), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final JTextArea txtInfo = new JTextArea(5, 40), txtReason = InputKit.area(3, 28, 200, Rules.TEXT_TYPING);
    private final JTextField txtConfirm = InputKit.field(28, 50, Rules.TITLE_TYPING);
    private final JLabel lblReason = InputKit.counter(txtReason, 200), lblHint = InputKit.hintLabel();
    private final JButton btnRetire = new JButton("Retire group");

    public RetireGroupView() {
        super("Retire your group when it has finished its work - this cannot be undone");
        txtInfo.setEditable(false);
        txtInfo.setLineWrap(true);
        txtInfo.setWrapStyleWord(true);
        txtInfo.setText(controller.consequences());   // DEFINED IN: controller/GroupManagementController.java -> RetireGroupController.consequences()
        form.setBorder(new TitledBorder("Retire group"));
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(form, g, r++, "What will happen:", new JScrollPane(txtInfo));
        InputKit.addRow(form, g, r++, "Reason* (10-200 characters):", new JScrollPane(txtReason));
        InputKit.addRow(form, g, r++, "", lblReason);
        InputKit.addRow(form, g, r++, "Type the group name to confirm*:", txtConfirm);
        buttons.add(btnRetire);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        body.add(InputKit.topAnchored(form), BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        InputKit.onChange(txtReason, this::update);
        InputKit.onChange(txtConfirm, this::update);
        btnRetire.addActionListener(e -> retire());
        applyStyle();
        if (!controller.allowed()) {   // DEFINED IN: controller/GroupManagementController.java -> RetireGroupController.allowed()
            InputKit.setEnabledDeep(form, false);
            btnRetire.setEnabled(false);
            Theme.setHint(lblHint, controller.blockedMessage(), false);   // DEFINED IN: controller/GroupManagementController.java -> RetireGroupController.blockedMessage()
        } else update();
    }

    private void update() {
        String hint = controller.check(txtReason.getText(), txtConfirm.getText());   // DEFINED IN: controller/GroupManagementController.java -> RetireGroupController.check()
        btnRetire.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Retire group'." : hint, hint == null);
    }

    private void retire() {
        int ok = JOptionPane.showConfirmDialog(this, "Retire the group for good?", "Confirm Retirement", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        Result res = controller.retire(txtReason.getText(), txtConfirm.getText());   // DEFINED IN: controller/GroupManagementController.java -> RetireGroupController.retire()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Retirement Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, res.message, "Group Retired", JOptionPane.INFORMATION_MESSAGE);
        goDashboard();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblReason);
        Theme.note(lblHint);
        Theme.danger(btnRetire);
        txtInfo.setBackground(Theme.FIELD_RO);
        finishLayout();
    }
}

