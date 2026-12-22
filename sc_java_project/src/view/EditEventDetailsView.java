package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.text.DefaultFormatter;
import java.awt.*;
import java.time.LocalDate;
import controller.EventManagementController.EditEventDetailsController;
import model.Events.Event;
import model.Result;
import model.Rules;

/** Edit Event Details. */
public class EditEventDetailsView extends FunctionPanel {
    private final EditEventDetailsController controller = new EditEventDetailsController();
    private final JPanel form = new JPanel(new GridBagLayout()), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final JComboBox<Event> comboEvent = new JComboBox<>();
    private final JTextField txtType = InputKit.readOnly(28), txtName = InputKit.field(28, 50, Rules.TITLE_TYPING), txtVenue = InputKit.field(28, 60, Rules.LINE_TYPING);
    private final JSpinner spDate = new JSpinner(), spFee = new JSpinner(new SpinnerNumberModel(0, 0, 100000, 50));
    private final JTextArea txtDesc = InputKit.area(3, 28, 300, Rules.TEXT_TYPING);
    private final JLabel lblDesc = InputKit.counter(txtDesc, 300), lblLocks = InputKit.hintLabel(), lblHint = InputKit.hintLabel();
    private final JButton btnSave = new JButton("Save changes");
    private boolean loading;

    public EditEventDetailsView() {
        super("Change the details of an event that has not ended - members are alerted");
        JSpinner.NumberEditor feeEditor = new JSpinner.NumberEditor(spFee, "#,##0");
        spFee.setEditor(feeEditor);
        ((DefaultFormatter) feeEditor.getTextField().getFormatter()).setAllowsInvalid(false);
        ((DefaultFormatter) feeEditor.getTextField().getFormatter()).setCommitsOnValidEdit(true);
        InputKit.bindDate(spDate, LocalDate.now(), LocalDate.now().plusYears(2), LocalDate.now());
        for (Event e : controller.events()) comboEvent.addItem(e);   // DEFINED IN: controller/EventManagementController.java -> EditEventDetailsController.events()
        comboEvent.setSelectedIndex(-1);

        form.setBorder(new TitledBorder("Event details"));
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(form, g, r++, "Event* (not ended):", comboEvent);
        InputKit.addRow(form, g, r++, "Event type [fixed]:", txtType);
        InputKit.addRow(form, g, r++, "Event name*:", txtName);
        InputKit.addRow(form, g, r++, "Venue*:", txtVenue);
        InputKit.addRow(form, g, r++, "Event date*:", spDate);
        InputKit.addRow(form, g, r++, "Registration fee (Rs.):", spFee);
        InputKit.addRow(form, g, r++, "Description*:", new JScrollPane(txtDesc));
        InputKit.addRow(form, g, r++, "", lblDesc);
        InputKit.addRow(form, g, r++, "", lblLocks);
        buttons.add(btnSave);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        body.add(InputKit.topAnchored(form), BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        comboEvent.addActionListener(e -> eventChosen());
        InputKit.onChange(txtName, this::update);
        InputKit.onChange(txtVenue, this::update);
        InputKit.onChange(txtDesc, this::update);
        spDate.addChangeListener(e -> update());
        spFee.addChangeListener(e -> update());
        btnSave.addActionListener(e -> save());
        applyStyle();
        if (!controller.allowed()) disable(controller.blockedMessage());   // DEFINED IN: controller/EventManagementController.java -> EditEventDetailsController.allowed(); controller/EventManagementController.java -> EditEventDetailsController.blockedMessage()
        else if (comboEvent.getItemCount() == 0) disable("Your group has no upcoming events to edit.");
        else update();
    }

    private void disable(String message) {
        InputKit.setEnabledDeep(form, false);
        btnSave.setEnabled(false);
        Theme.setHint(lblHint, message, false);
    }

    private Event selected() { return (Event) comboEvent.getSelectedItem(); }

    private int fee() { return ((Number) spFee.getValue()).intValue(); }

    private LocalDate date() { return InputKit.toLocalDate((java.util.Date) spDate.getValue()); }

    /** Loads the event into the fields and locks what the rules protect. */
    private void eventChosen() {
        Event e = selected();
        loading = true;
        if (e != null) {
            txtType.setText(e.eventType);
            txtName.setText(e.eventName);
            txtVenue.setText(e.venue);
            txtDesc.setText(e.eventDescription);
            spFee.setValue(e.eventFee.intValue());
            LocalDate min = e.eventDate.isBefore(LocalDate.now()) ? e.eventDate : LocalDate.now();
            InputKit.bindDate(spDate, min, LocalDate.now().plusYears(2), e.eventDate);
            spDate.setEnabled(!controller.dateLocked(e));   // DEFINED IN: controller/EventManagementController.java -> EditEventDetailsController.dateLocked()
            spFee.setEnabled(!controller.feeLocked(e));   // DEFINED IN: controller/EventManagementController.java -> EditEventDetailsController.feeLocked()
            String locks = (controller.dateLocked(e) ? "Date is fixed: the event has schedule entries.  " : "")   // DEFINED IN: controller/EventManagementController.java -> EditEventDetailsController.dateLocked()
                    + (controller.feeLocked(e) ? "Fee is fixed: members have registered." : "");   // DEFINED IN: controller/EventManagementController.java -> EditEventDetailsController.feeLocked()
            lblLocks.setText(locks.isEmpty() ? " " : locks);
        }
        loading = false;
        update();
    }

    private void update() {
        if (loading) return;
        String hint = controller.check(selected(), txtName.getText(), txtVenue.getText(), date(), fee(), txtDesc.getText());   // DEFINED IN: controller/EventManagementController.java -> EditEventDetailsController.check()
        btnSave.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Save changes'." : hint, hint == null);
    }

    private void save() {
        Event e = selected();
        Result res = controller.save(e, txtName.getText(), txtVenue.getText(), date(), fee(), txtDesc.getText());   // DEFINED IN: controller/EventManagementController.java -> EditEventDetailsController.save()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Edit Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, res.message, "Event Updated", JOptionPane.INFORMATION_MESSAGE);
        comboEvent.repaint();
        changed();
        eventChosen();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblDesc);
        Theme.note(lblLocks);
        Theme.note(lblHint);
        Theme.primary(btnSave);
        finishLayout();
    }
}

