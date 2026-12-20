package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.DefaultFormatter;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import controller.EventManagementController.EstablishEventFrameworkController;
import model.Events.Event;
import model.Result;
import model.Rules;
import model.Support.Session;
import model.Support.Status;
import model.Users.GroupLeader;

/** Establish a framework for an event. */
public class EstablishEventFrameworkView extends FunctionPanel {
    private final EstablishEventFrameworkController controller = new EstablishEventFrameworkController();
    private final JPanel form = new JPanel(new GridBagLayout());
    private final JTextField txtLeader = InputKit.readOnly(28), txtGroup = InputKit.readOnly(28), txtArea = InputKit.readOnly(28);
    private final JTextField txtName = InputKit.field(28, 50, Rules.TITLE_TYPING);
    private final JLabel lblName = InputKit.counter(txtName, 50);
    private final JComboBox<String> comboType = new JComboBox<>(Status.EVENT_TYPES);
    private final JTextField txtVenue = InputKit.field(28, 60, Rules.LINE_TYPING);
    private final JLabel lblVenue = InputKit.counter(txtVenue, 60);
    private final JSpinner spDate = new JSpinner();
    private final JSpinner spFee = new JSpinner(new SpinnerNumberModel(0, 0, 100000, 50));
    private final JTextArea txtDesc = InputKit.area(3, 28, 300, Rules.TEXT_TYPING);
    private final JLabel lblDesc = InputKit.counter(txtDesc, 300);
    private final DefaultTableModel itemsModel = new DefaultTableModel(new String[]{"Item name", "Description"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable itemsTable = new JTable(itemsModel);
    private final JTextField txtItemName = InputKit.field(12, 30, Rules.ITEM_TYPING);
    private final JTextField txtItemDesc = InputKit.field(16, 100, Rules.LINE_TYPING);
    private final JButton btnAdd = new JButton("Add"), btnRemove = new JButton("Remove"),
            btnConfirm = new JButton("Confirm establishment"), btnCancel = new JButton("Cancel");
    private final JLabel lblHint = InputKit.hintLabel();
    private final JTextArea output = new JTextArea(4, 50);
    private final JScrollPane itemScroll = new JScrollPane(itemsTable), outScroll = new JScrollPane(output);
    private final JPanel itemEntry = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0)), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final LocalDate tomorrow = LocalDate.now().plusDays(1);
    private boolean suggested;

    public EstablishEventFrameworkView() {
        super("Define the event, its location and the items of interest to record");
        InputKit.bindDate(spDate, tomorrow, tomorrow.plusYears(2), tomorrow);
        JSpinner.NumberEditor feeEditor = new JSpinner.NumberEditor(spFee, "#,##0");
        spFee.setEditor(feeEditor);
        ((DefaultFormatter) feeEditor.getTextField().getFormatter()).setAllowsInvalid(false);
        ((DefaultFormatter) feeEditor.getTextField().getFormatter()).setCommitsOnValidEdit(true);
        output.setEditable(false);
        itemScroll.setPreferredSize(new Dimension(300, 80));
        outScroll.setBorder(new TitledBorder("Output: Event Framework"));

        form.setBorder(new TitledBorder("Event details"));
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(form, g, r++, "Group Leader [system retrieved]:", txtLeader);
        InputKit.addRow(form, g, r++, "Group [system retrieved]:", txtGroup);
        InputKit.addRow(form, g, r++, "Area [system retrieved]:", txtArea);
        InputKit.addRow(form, g, r++, "Event name* (letters, digits, -):", pair(txtName, lblName));
        InputKit.addRow(form, g, r++, "Event type*:", comboType);
        InputKit.addRow(form, g, r++, "Event location (venue)*:", pair(txtVenue, lblVenue));
        InputKit.addRow(form, g, r++, "Event date* (after today):", spDate);
        InputKit.addRow(form, g, r++, "Registration fee (Rs.):", spFee);
        InputKit.addRow(form, g, r++, "Description*:", new JScrollPane(txtDesc));
        InputKit.addRow(form, g, r++, "", lblDesc);
        itemEntry.add(new JLabel("Item:"));
        itemEntry.add(txtItemName);
        itemEntry.add(new JLabel("Details:"));
        itemEntry.add(txtItemDesc);
        itemEntry.add(btnAdd);
        itemEntry.add(btnRemove);
        InputKit.addRow(form, g, r++, "Event items* (suggested for type):", itemEntry);
        InputKit.addRow(form, g, r++, "", itemScroll);

        buttons.add(btnCancel);
        buttons.add(btnConfirm);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        south.add(outScroll, BorderLayout.SOUTH);
        body.add(InputKit.topAnchored(form), BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        wire();
        applyStyle();
        refresh();
    }

    private JPanel pair(JComponent main, JComponent side) {
        JPanel p = new JPanel(new BorderLayout(6, 0));
        p.add(main, BorderLayout.CENTER);
        p.add(side, BorderLayout.EAST);
        return p;
    }

    private void wire() {
        comboType.addActionListener(e -> {
            if (suggested || itemsModel.getRowCount() == 0) loadSuggestions();
            update();
        });
        btnAdd.addActionListener(e -> {
            itemsModel.addRow(new Object[]{Rules.clean(txtItemName.getText()), Rules.clean(txtItemDesc.getText())});
            txtItemName.setText("");
            txtItemDesc.setText("");
            suggested = false;
            update();
        });
        btnRemove.addActionListener(e -> {
            int row = itemsTable.getSelectedRow();
            if (row >= 0) itemsModel.removeRow(row);
            suggested = false;
            update();
        });
        itemsTable.getSelectionModel().addListSelectionListener(e -> update());
        for (JTextField f : new JTextField[]{txtName, txtVenue, txtItemName, txtItemDesc}) InputKit.onChange(f, this::update);
        InputKit.onChange(txtDesc, this::update);
        spDate.addChangeListener(e -> update());
        btnConfirm.addActionListener(e -> confirm());
        btnCancel.addActionListener(e -> {
            int c = JOptionPane.showConfirmDialog(this, "Discard this framework and clear the form?", "Cancel establishment", JOptionPane.YES_NO_OPTION);
            if (c == JOptionPane.YES_OPTION) {
                resetForm();
                output.setText("Group Leader cancelled the framework establishment.");
            }
        });
    }

    private List<String> itemNames() {
        List<String> names = new ArrayList<>();
        for (int i = 0; i < itemsModel.getRowCount(); i++) names.add(itemsModel.getValueAt(i, 0).toString());
        return names;
    }

    private void loadSuggestions() {
        itemsModel.setRowCount(0);
        for (String[] row : controller.model().suggestions((String) comboType.getSelectedItem())) itemsModel.addRow(row);   // DEFINED IN: controller/EventManagementController.java -> EstablishEventFrameworkController.model()
        suggested = true;
    }

    private void update() {
        boolean allowed = controller.allowed();   // DEFINED IN: controller/EventManagementController.java -> EstablishEventFrameworkController.allowed()
        String itemProblem = controller.checkItem(txtItemName.getText(), txtItemDesc.getText(), itemNames());   // DEFINED IN: controller/EventManagementController.java -> EstablishEventFrameworkController.checkItem()
        btnAdd.setEnabled(allowed && itemProblem == null);
        btnRemove.setEnabled(allowed && itemsTable.getSelectedRow() >= 0);
        String hint = controller.check(txtName.getText(), (String) comboType.getSelectedItem(), txtVenue.getText(),   // DEFINED IN: controller/EventManagementController.java -> EstablishEventFrameworkController.check()
                InputKit.toLocalDate((java.util.Date) spDate.getValue()), txtDesc.getText(), itemsModel.getRowCount());
        btnConfirm.setEnabled(allowed && hint == null);
        btnCancel.setEnabled(allowed);
        Theme.setHint(lblHint, hint == null ? "All inputs are valid. Click 'Confirm establishment'." : hint, hint == null);
    }

    private void confirm() {
        List<String[]> items = new ArrayList<>();
        for (int i = 0; i < itemsModel.getRowCount(); i++) {
            items.add(new String[]{itemsModel.getValueAt(i, 0).toString(), itemsModel.getValueAt(i, 1).toString()});
        }
        Result res = controller.establish(txtName.getText(), (String) comboType.getSelectedItem(), txtVenue.getText(),   // DEFINED IN: controller/EventManagementController.java -> EstablishEventFrameworkController.establish()
                InputKit.toLocalDate((java.util.Date) spDate.getValue()), ((Number) spFee.getValue()).intValue(),
                txtDesc.getText(), items);
        if (!res.ok && "DUPLICATE".equals(res.code)) {
            int c = JOptionPane.showOptionDialog(this, res.message + "\nRe-enter the details or cancel the establishment?",
                    "Duplicate Framework", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null,
                    new Object[]{"Re-enter details", "Cancel establishment"}, "Re-enter details");
            if (c == 1) {
                resetForm();
                output.setText("Group Leader cancelled the framework establishment.");
            }
            return;
        }
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Input Rejected", JOptionPane.ERROR_MESSAGE);
            return;
        }
        output.setText(controller.describe((Event) res.data));   // DEFINED IN: controller/EventManagementController.java -> EstablishEventFrameworkController.describe()
        JOptionPane.showMessageDialog(this, res.message, "Success", JOptionPane.INFORMATION_MESSAGE);
        changed();
        String shown = output.getText();
        resetForm();
        output.setText(shown);
    }

    private void resetForm() {
        txtName.setText("");
        txtVenue.setText("");
        txtDesc.setText("");
        comboType.setSelectedIndex(0);
        spDate.setValue(InputKit.toDate(tomorrow));
        spFee.setValue(0);
        txtItemName.setText("");
        txtItemDesc.setText("");
        loadSuggestions();
        update();
    }

    private void refresh() {
        boolean allowed = controller.allowed();   // DEFINED IN: controller/EventManagementController.java -> EstablishEventFrameworkController.allowed()
        GroupLeader gl = controller.model().leader();   // DEFINED IN: controller/EventManagementController.java -> EstablishEventFrameworkController.model()
        if (gl != null && gl.group != null) {
            txtLeader.setText(gl.name + " (ID " + gl.userID + ")");
            txtGroup.setText(gl.group.groupName + " (ID " + gl.group.groupID + ", " + gl.group.groupStatus + ")");
            txtArea.setText(gl.group.area.areaName);
        } else {
            txtLeader.setText(Session.current == null ? "-" : Session.current.name);
            txtGroup.setText("-");
            txtArea.setText("-");
        }
        for (Component c : form.getComponents()) {
            if (c != txtLeader && c != txtGroup && c != txtArea) InputKit.setEnabledDeep(c, allowed);
        }
        if (itemsModel.getRowCount() == 0) loadSuggestions();
        update();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblName);
        Theme.note(lblVenue);
        Theme.note(lblDesc);
        Theme.note(lblHint);
        Theme.primary(btnConfirm);
        Theme.danger(btnCancel);
        output.setBackground(Theme.FIELD_RO);
        finishLayout();
    }
}

