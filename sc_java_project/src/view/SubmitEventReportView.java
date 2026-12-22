package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import controller.EventManagementController.SubmitEventReportController;
import model.Events.Event;
import model.Events.EventItem;
import model.Result;
import model.Rules;

/** Submit Event Report. */
public class SubmitEventReportView extends FunctionPanel {
    private final SubmitEventReportController controller = new SubmitEventReportController();
    private final JPanel form = new JPanel(new GridBagLayout()), itemPanel = new JPanel(new GridBagLayout()), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final JComboBox<Event> comboEvent = new JComboBox<>();
    private final JSpinner spParticipants = new JSpinner(new SpinnerNumberModel(0, 0, 1000, 1));
    private final List<JSpinner> itemSpinners = new ArrayList<>();
    private final JTextArea txtSummary = InputKit.area(4, 28, 1000, Rules.TEXT_TYPING);
    private final JLabel lblCount = InputKit.counter(txtSummary, 1000), lblPrev = InputKit.hintLabel(), lblHint = InputKit.hintLabel();
    private final JButton btnSubmit = new JButton("Submit report");

    public SubmitEventReportView() {
        super("Report on an event that was held - the Site Admin validates it");
        for (Event e : controller.events()) comboEvent.addItem(e);   // DEFINED IN: controller/EventManagementController.java -> SubmitEventReportController.events()
        comboEvent.setSelectedIndex(-1);
        itemPanel.setBorder(new TitledBorder("Results of the event items"));

        form.setBorder(new TitledBorder("Report details"));
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(form, g, r++, "Event* (held, needs a report):", comboEvent);
        InputKit.addRow(form, g, r++, "", lblPrev);
        InputKit.addRow(form, g, r++, "Participants* (0-1000):", spParticipants);
        InputKit.addRow(form, g, r++, "Item results:", itemPanel);
        InputKit.addRow(form, g, r++, "Summary* (20-1000 characters):", new JScrollPane(txtSummary));
        InputKit.addRow(form, g, r++, "", lblCount);
        buttons.add(btnSubmit);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        body.add(InputKit.topAnchored(form), BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        comboEvent.addActionListener(e -> eventChosen());
        spParticipants.addChangeListener(e -> update());
        InputKit.onChange(txtSummary, this::update);
        btnSubmit.addActionListener(e -> submit());
        applyStyle();
        if (!controller.allowed()) disable(controller.blockedMessage());   // DEFINED IN: controller/EventManagementController.java -> SubmitEventReportController.allowed(); controller/EventManagementController.java -> SubmitEventReportController.blockedMessage()
        else if (comboEvent.getItemCount() == 0) disable("None of your events is waiting for a report.");
        else update();
    }

    private void disable(String message) {
        InputKit.setEnabledDeep(form, false);
        btnSubmit.setEnabled(false);
        Theme.setHint(lblHint, message, false);
    }

    private Event selected() { return (Event) comboEvent.getSelectedItem(); }

    private int[] itemValues() {
        int[] v = new int[itemSpinners.size()];
        for (int i = 0; i < v.length; i++) v[i] = ((Number) itemSpinners.get(i).getValue()).intValue();
        return v;
    }

    /** One number box per item of interest defined in the event framework. */
    private void eventChosen() {
        Event e = selected();
        itemPanel.removeAll();
        itemSpinners.clear();
        GridBagConstraints g = InputKit.gbc();
        int row = 0;
        if (e != null) {
            for (EventItem it : e.items) {
                JSpinner sp = new JSpinner(new SpinnerNumberModel(0, 0, 100000, 1));
                sp.addChangeListener(x -> update());
                itemSpinners.add(sp);
                InputKit.addRow(itemPanel, g, row++, it.itemName + ":", sp);
            }
        }
        lblPrev.setText(controller.previousNotes(e));   // DEFINED IN: controller/EventManagementController.java -> SubmitEventReportController.previousNotes()
        Theme.apply(itemPanel);
        itemPanel.revalidate();
        itemPanel.repaint();
        update();
    }

    private void update() {
        String hint = controller.check(selected(), ((Number) spParticipants.getValue()).intValue(), txtSummary.getText());   // DEFINED IN: controller/EventManagementController.java -> SubmitEventReportController.check()
        btnSubmit.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Submit report'." : hint, hint == null);
    }

    private void submit() {
        Event e = selected();
        Result res = controller.submit(e, ((Number) spParticipants.getValue()).intValue(), itemValues(), txtSummary.getText());   // DEFINED IN: controller/EventManagementController.java -> SubmitEventReportController.submit()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Submission Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, res.message, "Report Submitted", JOptionPane.INFORMATION_MESSAGE);
        comboEvent.removeItem(e);
        comboEvent.setSelectedIndex(-1);
        txtSummary.setText("");
        spParticipants.setValue(0);
        changed();
        update();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblCount);
        Theme.note(lblPrev);
        Theme.note(lblHint);
        Theme.primary(btnSubmit);
        finishLayout();
    }
}

