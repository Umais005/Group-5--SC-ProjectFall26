package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import controller.GroupManagementController.GroupEstablishmentRequestController;
import model.Groups.Area;
import model.Request;
import model.Result;
import model.Rules;
import model.Support.Session;

/** Request for Group Establishment. */
public class GroupEstablishmentRequestView extends FunctionPanel {
    private final GroupEstablishmentRequestController controller = new GroupEstablishmentRequestController();
    private final JPanel form = new JPanel(new GridBagLayout()), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final JTextField txtLeader = InputKit.readOnly(28), txtName = InputKit.field(28, 50, Rules.TITLE_TYPING);
    private final JComboBox<Area> comboArea = new JComboBox<>();
    private final JTextArea txtDesc = InputKit.area(4, 28, 300, Rules.TEXT_TYPING);
    private final JLabel lblName = InputKit.counter(txtName, 50), lblDesc = InputKit.counter(txtDesc, 300), lblHint = InputKit.hintLabel();
    private final JButton btnSubmit = new JButton("Submit request"), btnCancel = new JButton("Cancel");
    private final DefaultTableModel hist = new DefaultTableModel(new String[]{"Request ID", "Group name", "Neighborhood", "Date", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JScrollPane histScroll = new JScrollPane(new JTable(hist));

    public GroupEstablishmentRequestView() {
        super("Ask the Site Admin to approve a new group for your neighborhood");
        txtLeader.setText(Session.current.name);
        for (Area a : controller.model().areas()) comboArea.addItem(a);   // DEFINED IN: controller/GroupManagementController.java -> GroupEstablishmentRequestController.model()
        comboArea.setSelectedItem(Session.current.area);
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        JPanel namePanel = new JPanel(new BorderLayout(6, 0));
        namePanel.add(txtName, BorderLayout.CENTER);
        namePanel.add(lblName, BorderLayout.EAST);
        InputKit.addRow(form, g, r++, "Group Leader [system retrieved]:", txtLeader);
        InputKit.addRow(form, g, r++, "Group name* (letters, digits, -):", namePanel);
        InputKit.addRow(form, g, r++, "Neighborhood*:", comboArea);
        InputKit.addRow(form, g, r++, "Description*:", new JScrollPane(txtDesc));
        InputKit.addRow(form, g, r++, "", lblDesc);
        form.setBorder(new TitledBorder("Group details"));
        histScroll.setBorder(new TitledBorder("Your earlier requests"));
        histScroll.setPreferredSize(new Dimension(300, 110));
        buttons.add(btnCancel);
        buttons.add(btnSubmit);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        south.add(histScroll, BorderLayout.SOUTH);
        body.add(InputKit.topAnchored(form), BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        InputKit.onChange(txtName, this::update);
        InputKit.onChange(txtDesc, this::update);
        comboArea.addActionListener(e -> update());
        btnCancel.addActionListener(e -> goDashboard());
        btnSubmit.addActionListener(e -> submit());
        applyStyle();
        loadHistory();
        update();
    }

    private void loadHistory() {
        hist.setRowCount(0);
        for (Request q : controller.history()) hist.addRow(new Object[]{q.requestID, q.groupName, q.area.areaName, q.requestDate, q.requestStatus});   // DEFINED IN: controller/GroupManagementController.java -> GroupEstablishmentRequestController.history()
    }

    private void update() {
        String hint = controller.check(txtName.getText(), (Area) comboArea.getSelectedItem(), txtDesc.getText());   // DEFINED IN: controller/GroupManagementController.java -> GroupEstablishmentRequestController.check()
        InputKit.setEnabledDeep(form, controller.allowed() && !controller.pending());   // DEFINED IN: controller/GroupManagementController.java -> GroupEstablishmentRequestController.allowed(); controller/GroupManagementController.java -> GroupEstablishmentRequestController.pending()
        txtLeader.setEnabled(true);
        btnSubmit.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Submit request'." : hint, hint == null);
    }

    private void submit() {
        Result res = controller.submit(txtName.getText(), (Area) comboArea.getSelectedItem(), txtDesc.getText());   // DEFINED IN: controller/GroupManagementController.java -> GroupEstablishmentRequestController.submit()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Request Rejected", JOptionPane.ERROR_MESSAGE);
            return;
        }
        txtName.setText("");
        txtDesc.setText("");
        loadHistory();
        update();
        JOptionPane.showMessageDialog(this, res.message, "Request Submitted", JOptionPane.INFORMATION_MESSAGE);
        changed();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblName);
        Theme.note(lblDesc);
        Theme.note(lblHint);
        Theme.primary(btnSubmit);
        finishLayout();
    }
}

