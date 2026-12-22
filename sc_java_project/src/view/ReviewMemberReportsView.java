package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import controller.MemberReportsController.ReviewMemberReportsController;
import model.Reports.MemberReport;
import model.Result;
import model.Rules;

/** Review Team Member Report. */
public class ReviewMemberReportsView extends FunctionPanel {
    private final ReviewMemberReportsController controller = new ReviewMemberReportsController();
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Report ID", "Event", "Team Member", "Team", "Date", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JScrollPane tableScroll = new JScrollPane(table);
    private final JTextArea detail = new JTextArea(6, 50);
    private final JScrollPane detailScroll = new JScrollPane(detail);
    private final JRadioButton rbApprove = new JRadioButton("Approve report", true), rbReturn = new JRadioButton("Request additional information");
    private final JTextArea feedback = InputKit.area(3, 40, 300, Rules.TEXT_TYPING);
    private final JLabel lblCount = InputKit.counter(feedback, 300), lblHint = InputKit.hintLabel();
    private final JButton btnSubmit = new JButton("Submit decision");
    private final JPanel decision = new JPanel(new GridBagLayout()), south = new JPanel(new BorderLayout()), bp = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final List<MemberReport> shown = new ArrayList<>();

    public ReviewMemberReportsView() {
        super("Approve a submitted report or ask the team member for more information");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableScroll.setBorder(new TitledBorder("Team member reports of your group"));
        tableScroll.setPreferredSize(new Dimension(300, 140));
        detail.setEditable(false);
        detail.setLineWrap(true);
        detail.setWrapStyleWord(true);
        detailScroll.setBorder(new TitledBorder("Report details (read-only)"));
        ButtonGroup bg = new ButtonGroup();
        bg.add(rbApprove);
        bg.add(rbReturn);
        decision.setBorder(new TitledBorder("Decision"));
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(decision, g, r++, "Decision*:", rbApprove);
        InputKit.addRow(decision, g, r++, "", rbReturn);
        InputKit.addRow(decision, g, r++, "Feedback (required to request information):", new JScrollPane(feedback));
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
            MemberReport mr = selected();
            detail.setText(mr == null ? "" : controller.details(mr));   // DEFINED IN: controller/MemberReportsController.java -> ReviewMemberReportsController.details()
            update();
        });
        InputKit.onChange(feedback, this::update);
        rbApprove.addActionListener(e -> update());
        rbReturn.addActionListener(e -> update());
        btnSubmit.addActionListener(e -> submit());
        loadTable();
        applyStyle();
        update();
    }

    private MemberReport selected() {
        int row = table.getSelectedRow();
        return row >= 0 && row < shown.size() ? shown.get(row) : null;
    }

    private void loadTable() {
        model.setRowCount(0);
        shown.clear();
        for (MemberReport mr : controller.reports()) {   // DEFINED IN: controller/MemberReportsController.java -> ReviewMemberReportsController.reports()
            shown.add(mr);
            model.addRow(new Object[]{mr.mReportID, mr.event.eventName, mr.author.name, mr.mReportType, mr.mReportDate, mr.mReportStatus});
        }
        detail.setText("");
    }

    private void update() {
        MemberReport sel = selected();
        InputKit.setEnabledDeep(decision, controller.allowed() && sel != null && sel.isReviewable());   // DEFINED IN: controller/MemberReportsController.java -> ReviewMemberReportsController.allowed()
        String hint = controller.check(sel, rbApprove.isSelected(), feedback.getText());   // DEFINED IN: controller/MemberReportsController.java -> ReviewMemberReportsController.check()
        btnSubmit.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Submit decision'." : hint, hint == null);
    }

    private void submit() {
        Result res = controller.submit(selected(), rbApprove.isSelected(), feedback.getText());   // DEFINED IN: controller/MemberReportsController.java -> ReviewMemberReportsController.submit()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Review Rejected", JOptionPane.ERROR_MESSAGE);
            return;
        }
        feedback.setText("");
        loadTable();
        update();
        JOptionPane.showMessageDialog(this, res.message, "Review Recorded", JOptionPane.INFORMATION_MESSAGE);
        changed();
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

