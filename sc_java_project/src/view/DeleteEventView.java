package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import controller.EventManagementController.DeleteEventController;
import model.Events.Event;
import model.Result;
import model.Rules;

/** Delete Event. */
public class DeleteEventView extends FunctionPanel {
    private final DeleteEventController controller = new DeleteEventController();
    private final JPanel form = new JPanel(new GridBagLayout()), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final JComboBox<Event> comboEvent = new JComboBox<>();
    private final JTextArea txtInfo = new JTextArea(5, 40), txtReason = InputKit.area(3, 28, 200, Rules.TEXT_TYPING);
    private final JLabel lblReason = InputKit.counter(txtReason, 200), lblHint = InputKit.hintLabel();
    private final JCheckBox chkConfirm = new JCheckBox("I understand that this cannot be undone");
    private final JButton btnDelete = new JButton("Delete event");

    public DeleteEventView() {
        super("Delete an event that has not ended - registrations are cancelled and paid fees refunded");
        for (Event e : controller.events()) comboEvent.addItem(e);   // DEFINED IN: controller/EventManagementController.java -> DeleteEventController.events()
        comboEvent.setSelectedIndex(-1);
        txtInfo.setEditable(false);
        txtInfo.setLineWrap(true);
        txtInfo.setWrapStyleWord(true);

        form.setBorder(new TitledBorder("Event to delete"));
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(form, g, r++, "Event* (not ended):", comboEvent);
        InputKit.addRow(form, g, r++, "What will happen:", new JScrollPane(txtInfo));
        InputKit.addRow(form, g, r++, "Reason* (10-200 characters):", new JScrollPane(txtReason));
        InputKit.addRow(form, g, r++, "", lblReason);
        InputKit.addRow(form, g, r++, "Confirmation*:", chkConfirm);
        buttons.add(btnDelete);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        body.add(InputKit.topAnchored(form), BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        comboEvent.addActionListener(e -> {
            Event sel = (Event) comboEvent.getSelectedItem();
            txtInfo.setText(sel == null ? "" : controller.consequences(sel));   // DEFINED IN: controller/EventManagementController.java -> DeleteEventController.consequences()
            update();
        });
        InputKit.onChange(txtReason, this::update);
        chkConfirm.addActionListener(e -> update());
        btnDelete.addActionListener(e -> delete());
        applyStyle();
        if (!controller.allowed()) disable(controller.blockedMessage());   // DEFINED IN: controller/EventManagementController.java -> DeleteEventController.allowed(); controller/EventManagementController.java -> DeleteEventController.blockedMessage()
        else if (comboEvent.getItemCount() == 0) disable("Your group has no upcoming events to delete.");
        else update();
    }

    private void disable(String message) {
        InputKit.setEnabledDeep(form, false);
        btnDelete.setEnabled(false);
        Theme.setHint(lblHint, message, false);
    }

    private void update() {
        String hint = controller.check((Event) comboEvent.getSelectedItem(), txtReason.getText(), chkConfirm.isSelected());   // DEFINED IN: controller/EventManagementController.java -> DeleteEventController.check()
        btnDelete.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Delete event'." : hint, hint == null);
    }

    private void delete() {
        Event e = (Event) comboEvent.getSelectedItem();
        int ok = JOptionPane.showConfirmDialog(this, "Delete '" + e.eventName + "' now?", "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        Result res = controller.delete(e, txtReason.getText(), chkConfirm.isSelected());   // DEFINED IN: controller/EventManagementController.java -> DeleteEventController.delete()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Deletion Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, res.message, "Event Deleted", JOptionPane.INFORMATION_MESSAGE);
        comboEvent.removeItem(e);
        comboEvent.setSelectedIndex(-1);
        txtReason.setText("");
        chkConfirm.setSelected(false);
        txtInfo.setText("");
        changed();
        update();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblReason);
        Theme.note(lblHint);
        Theme.danger(btnDelete);
        txtInfo.setBackground(Theme.FIELD_RO);
        finishLayout();
    }
}

