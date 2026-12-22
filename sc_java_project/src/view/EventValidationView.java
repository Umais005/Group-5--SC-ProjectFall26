package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import controller.EventValidationController;
import model.Reports.EventReport;
import model.Result;
import model.Rules;

/** Validate and review events. */
public class EventValidationView extends FunctionPanel {
    private final EventValidationController controller = new EventValidationController();
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Report ID", "Event", "Group", "Submitted by", "Date", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JScrollPane tableScroll = new JScrollPane(table);
    private final JTextArea detail = new JTextArea(5, 50);
    private final JScrollPane detailScroll = new JScrollPane(detail);
    private final JRadioButton rbApprove = new JRadioButton("Approve report and add relevant information (status: Validated)", true);
    private final JRadioButton rbRequest = new JRadioButton("Ask Group Leader for additional information (status: Returned)");
    private final JTextArea notes = InputKit.area(4, 40, 300, Rules.TEXT_TYPING);
    private final JLabel lblCount = InputKit.counter(notes, 300), lblHint = InputKit.hintLabel();
    private final JButton btnSubmit = new JButton("Submit review decision");
    private final JPanel decision = new JPanel(new GridBagLayout()), south = new JPanel(new BorderLayout()), bp = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final List<EventReport> shown = new ArrayList<>();

    public EventValidationView() {
        super("Select a submitted event report, then approve it or ask for more information");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableScroll.setBorder(new TitledBorder("Reports tab - select an event report"));
        tableScroll.setPreferredSize(new Dimension(300, 150));
        detail.setEditable(false);
        detail.setLineWrap(true);
        detail.setWrapStyleWord(true);
        detailScroll.setBorder(new TitledBorder("Report details (read-only)"));
        ButtonGroup bg = new ButtonGroup();
        bg.add(rbApprove);
        bg.add(rbRequest);
        decision.setBorder(new TitledBorder("Admin decision"));
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(decision, g, r++, "Decision*:", rbApprove);
        InputKit.addRow(decision, g, r++, "", rbRequest);
        InputKit.addRow(decision, g, r++, "Relevant information / what is missing*:", new JScrollPane(notes));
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
            EventReport er = selected();
            detail.setText(er == null ? "" : controller.details(er));   // DEFINED IN: controller/EventValidationController.java -> EventValidationController.details()
            update();
        });
        InputKit.onChange(notes, this::update);
        rbApprove.addActionListener(e -> update());
        rbRequest.addActionListener(e -> update());
        btnSubmit.addActionListener(e -> submit());
        loadTable();
        applyStyle();
    }

    private EventReport selected() {
        int row = table.getSelectedRow();
        return row >= 0 && row < shown.size() ? shown.get(row) : null;
    }

    private void loadTable() {
        model.setRowCount(0);
        shown.clear();
        DateTimeFormatter df = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        for (EventReport er : controller.model().reports()) {   // DEFINED IN: controller/EventValidationController.java -> EventValidationController.model()
            shown.add(er);
            model.addRow(new Object[]{er.eReportID, er.event.eventName, er.event.group.groupName, er.author.name,
                    er.eReportDate.format(df), er.eReportStatus});
        }
        detail.setText("");
        update();
    }

    private void update() {
        EventReport sel = selected();
        boolean canReview = controller.allowed() && controller.reviewable(sel);   // DEFINED IN: controller/EventValidationController.java -> EventValidationController.allowed(); controller/EventValidationController.java -> EventValidationController.reviewable()
        InputKit.setEnabledDeep(decision, canReview);
        String hint = controller.check(sel, notes.getText());   // DEFINED IN: controller/EventValidationController.java -> EventValidationController.check()
        btnSubmit.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Submit review decision'." : hint, hint == null);
    }

    private void submit() {
        Result res = controller.submit(selected(), rbApprove.isSelected(), notes.getText());   // DEFINED IN: controller/EventValidationController.java -> EventValidationController.submit()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Review Rejected", JOptionPane.ERROR_MESSAGE);
            return;
        }
        notes.setText("");
        loadTable();
        JOptionPane.showMessageDialog(this, res.message, "Review Recorded", JOptionPane.INFORMATION_MESSAGE);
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

