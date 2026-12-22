package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import controller.GroupManagementController.RequestGroupUnlockController;
import model.Groups.Group;
import model.Request;
import model.Result;
import model.Rules;

/** Request Group Unlock. */
public class RequestGroupUnlockView extends FunctionPanel {
    private final RequestGroupUnlockController controller = new RequestGroupUnlockController();
    private final JPanel form = new JPanel(new GridBagLayout()), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final JTextField txtGroup = InputKit.readOnly(28), txtLock = InputKit.readOnly(28);
    private final JTextArea txtReason = InputKit.area(4, 28, 300, Rules.TEXT_TYPING);
    private final JLabel lblReason = InputKit.counter(txtReason, 300), lblHint = InputKit.hintLabel();
    private final JButton btnSubmit = new JButton("Send unlock request");
    private final DefaultTableModel hist = new DefaultTableModel(new String[]{"Request ID", "Date", "Status", "Admin notes"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JScrollPane histScroll = new JScrollPane(new JTable(hist));

    public RequestGroupUnlockView() {
        super("Ask the Site Admin to unlock your group");
        Group g = controller.group();   // DEFINED IN: controller/GroupManagementController.java -> RequestGroupUnlockController.group()
        if (g != null) {
            txtGroup.setText(g.groupName);
            txtLock.setText(controller.lockInfo());   // DEFINED IN: controller/GroupManagementController.java -> RequestGroupUnlockController.lockInfo()
        }
        form.setBorder(new TitledBorder("Unlock request"));
        GridBagConstraints c = InputKit.gbc();
        int r = 0;
        InputKit.addRow(form, c, r++, "Group [system retrieved]:", txtGroup);
        InputKit.addRow(form, c, r++, "Why it was locked:", txtLock);
        InputKit.addRow(form, c, r++, "Your reason* (10-300 characters):", new JScrollPane(txtReason));
        InputKit.addRow(form, c, r++, "", lblReason);
        histScroll.setBorder(new TitledBorder("Your earlier unlock requests"));
        histScroll.setPreferredSize(new Dimension(300, 110));
        buttons.add(btnSubmit);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        south.add(histScroll, BorderLayout.SOUTH);
        body.add(InputKit.topAnchored(form), BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        InputKit.onChange(txtReason, this::update);
        btnSubmit.addActionListener(e -> submit());
        applyStyle();
        loadHistory();
        update();
    }

    private void loadHistory() {
        hist.setRowCount(0);
        for (Request q : controller.history()) hist.addRow(new Object[]{q.requestID, q.requestDate, q.requestStatus, q.decisionNote});   // DEFINED IN: controller/GroupManagementController.java -> RequestGroupUnlockController.history()
    }

    private void update() {
        String hint = controller.check(txtReason.getText());   // DEFINED IN: controller/GroupManagementController.java -> RequestGroupUnlockController.check()
        InputKit.setEnabledDeep(form, controller.allowed() && !controller.pending());   // DEFINED IN: controller/GroupManagementController.java -> RequestGroupUnlockController.allowed(); controller/GroupManagementController.java -> RequestGroupUnlockController.pending()
        txtGroup.setEnabled(true);
        txtLock.setEnabled(true);
        btnSubmit.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Send unlock request'." : hint, hint == null);
    }

    private void submit() {
        Result res = controller.submit(txtReason.getText());   // DEFINED IN: controller/GroupManagementController.java -> RequestGroupUnlockController.submit()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Request Rejected", JOptionPane.ERROR_MESSAGE);
            return;
        }
        txtReason.setText("");
        loadHistory();
        changed();
        update();
        JOptionPane.showMessageDialog(this, res.message, "Request Sent", JOptionPane.INFORMATION_MESSAGE);
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblReason);
        Theme.note(lblHint);
        Theme.primary(btnSubmit);
        finishLayout();
    }
}

