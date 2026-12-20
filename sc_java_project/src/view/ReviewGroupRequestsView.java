package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import controller.GroupAdministrationController.ReviewGroupRequestsController;
import model.Request;
import model.Result;
import model.Rules;

/** Review Group Requests. */
public class ReviewGroupRequestsView extends FunctionPanel {
    private final ReviewGroupRequestsController controller = new ReviewGroupRequestsController();
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Request ID", "Type", "Group", "Neighborhood", "Leader", "Date"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JScrollPane tableScroll = new JScrollPane(table);
    private final JTextArea detail = new JTextArea(4, 50);
    private final JScrollPane detailScroll = new JScrollPane(detail);
    private final JRadioButton rbApprove = new JRadioButton("Approve", true), rbReject = new JRadioButton("Reject");
    private final JTextArea note = InputKit.area(3, 40, 300, Rules.TEXT_TYPING);
    private final JLabel lblCount = InputKit.counter(note, 300), lblHint = InputKit.hintLabel();
    private final JButton btnSubmit = new JButton("Submit decision");
    private final JPanel decision = new JPanel(new GridBagLayout()), south = new JPanel(new BorderLayout()), bp = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final List<Request> shown = new ArrayList<>();

    public ReviewGroupRequestsView() {
        super("Approve or reject group establishment and unlock requests");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableScroll.setBorder(new TitledBorder("Requests waiting for a decision"));
        tableScroll.setPreferredSize(new Dimension(300, 140));
        detail.setEditable(false);
        detail.setLineWrap(true);
        detail.setWrapStyleWord(true);
        detailScroll.setBorder(new TitledBorder("Request details (read-only)"));
        ButtonGroup bg = new ButtonGroup();
        bg.add(rbApprove);
        bg.add(rbReject);
        decision.setBorder(new TitledBorder("Decision"));
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        JPanel choice = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        choice.add(rbApprove);
        choice.add(rbReject);
        InputKit.addRow(decision, g, r++, "Decision*:", choice);
        InputKit.addRow(decision, g, r++, "Notes (required to reject):", new JScrollPane(note));
        InputKit.addRow(decision, g, r++, "", lblCount);
        bp.add(btnSubmit);
        south.add(lblHint, BorderLayout.CENTER);
        south.add(bp, BorderLayout.EAST);
        JPanel centre = new JPanel(new BorderLayout(6, 6));
        centre.add(detailScroll, BorderLayout.NORTH);
        centre.add(decision, BorderLayout.CENTER);
        body.add(tableScroll, BorderLayout.NORTH);
        body.add(centre, BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            Request q = selected();
            detail.setText(q == null ? "" : controller.details(q));   // DEFINED IN: controller/GroupAdministrationController.java -> ReviewGroupRequestsController.details()
            update();
        });
        InputKit.onChange(note, this::update);
        rbApprove.addActionListener(e -> update());
        rbReject.addActionListener(e -> update());
        btnSubmit.addActionListener(e -> submit());
        loadTable();
        applyStyle();
        update();
    }

    private Request selected() {
        int row = table.getSelectedRow();
        return row >= 0 && row < shown.size() ? shown.get(row) : null;
    }

    private void loadTable() {
        model.setRowCount(0);
        shown.clear();
        for (Request q : controller.pending()) {   // DEFINED IN: controller/GroupAdministrationController.java -> ReviewGroupRequestsController.pending()
            shown.add(q);
            model.addRow(new Object[]{q.requestID, q.requestType, q.groupName, q.area.areaName, q.requester.name, q.requestDate});
        }
        detail.setText("");
    }

    private void update() {
        Request sel = selected();
        InputKit.setEnabledDeep(decision, controller.allowed() && sel != null);   // DEFINED IN: controller/GroupAdministrationController.java -> ReviewGroupRequestsController.allowed()
        String hint = controller.check(sel, rbApprove.isSelected(), note.getText());   // DEFINED IN: controller/GroupAdministrationController.java -> ReviewGroupRequestsController.check()
        btnSubmit.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Submit decision'." : hint, hint == null);
    }

    private void submit() {
        Result res = controller.decide(selected(), rbApprove.isSelected(), note.getText());   // DEFINED IN: controller/GroupAdministrationController.java -> ReviewGroupRequestsController.decide()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Decision Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        note.setText("");
        loadTable();
        changed();
        update();
        JOptionPane.showMessageDialog(this, res.message, "Decision Recorded", JOptionPane.INFORMATION_MESSAGE);
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblCount);
        Theme.note(lblHint);
        Theme.primary(btnSubmit);
        detail.setBackground(Theme.FIELD_RO);
        finishLayout();
    }
}

