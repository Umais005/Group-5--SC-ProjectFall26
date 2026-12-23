package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.time.LocalDate;
import controller.EventRegistrationController;
import model.Events.Event;
import model.Result;
import model.Rules;
import model.Support.Access;
import model.Groups.Group;
import model.Support.Session;
import model.Support.Status;
import model.Users.GroupMember;
import model.Users.User;

/** Registration for an event. */
public class EventRegistrationView extends FunctionPanel {
    private final EventRegistrationController controller = new EventRegistrationController();
    private final JPanel form = new JPanel(new GridBagLayout()), card = new JPanel(new GridBagLayout()), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final JTextField txtMember = InputKit.readOnly(28), txtDate = InputKit.readOnly(28), txtFee = InputKit.readOnly(28);
    private final JComboBox<Event> comboEvent = new JComboBox<>();
    private final JTextField txtEmail = InputKit.field(28, 60, Rules.EMAIL_TYPING), txtPhone = InputKit.field(28, 13, Rules.PHONE_TYPING);
    private final JRadioButton rbCard = new JRadioButton(Status.CARD), rbCash = new JRadioButton(Status.CASH);
    private final JTextField txtCard = InputKit.field(20, 16, Rules.DIGITS_16), txtCvv = InputKit.field(5, 3, Rules.DIGITS_3);
    private final JComboBox<Integer> comboMonth = new JComboBox<>(), comboYear = new JComboBox<>();
    private final JComboBox<Group> comboGroup = new JComboBox<>();
    private final JCheckBox chkFail = new JCheckBox("Demo: simulate insufficient funds");
    private final JButton btnPay = new JButton("Register and pay"), btnCancel = new JButton("Cancel");
    private final JLabel lblHint = InputKit.hintLabel();

    public EventRegistrationView() {
        super("Pick an event of your group and pay the registration fee");
        User u = Session.current;
        txtMember.setText(u.name);
        if (Access.inGroup(u)) {   // joined groups, the active one (chosen in My Groups) is pre-selected
            for (Group jg : ((GroupMember) u).groups) comboGroup.addItem(jg);
            comboGroup.setSelectedItem(((GroupMember) u).group);
        }
        txtEmail.setText(u.hasEmail() ? u.getEmail() : "");
        txtPhone.setText(u.phoneNo);
        reloadEvents();
        comboMonth.addItem(null);
        for (int m = 1; m <= 12; m++) comboMonth.addItem(m);
        comboYear.addItem(null);
        int y = LocalDate.now().getYear();
        for (int i = 0; i <= 10; i++) comboYear.addItem(y + i);
        ButtonGroup bg = new ButtonGroup();
        bg.add(rbCard);
        bg.add(rbCash);
        rbCard.setSelected(true);   // card is the most common way to pay
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(form, g, r++, "Member [system retrieved]:", txtMember);
        InputKit.addRow(form, g, r++, "Group* (joined groups):", comboGroup);
        InputKit.addRow(form, g, r++, "Event* (open for registration):", comboEvent);
        InputKit.addRow(form, g, r++, "Event date [system retrieved]:", txtDate);
        InputKit.addRow(form, g, r++, "Fee [system calculated]:", txtFee);
        InputKit.addRow(form, g, r++, "Email (name@domain.com):", txtEmail);
        InputKit.addRow(form, g, r++, "Phone (+92 and 10 digits):", txtPhone);
        JPanel methods = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        methods.add(rbCard);
        methods.add(rbCash);
        InputKit.addRow(form, g, r++, "Payment method*:", methods);
        form.setBorder(new TitledBorder("Registration details"));

        GridBagConstraints c = InputKit.gbc();
        int k = 0;
        JPanel exp = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        exp.add(new JLabel("Month"));
        exp.add(comboMonth);
        exp.add(new JLabel("Year"));
        exp.add(comboYear);
        InputKit.addRow(card, c, k++, "Card number* (16 digits):", txtCard);
        InputKit.addRow(card, c, k++, "Expiry*:", exp);
        InputKit.addRow(card, c, k++, "CVV* (3 digits):", txtCvv);
        InputKit.addRow(card, c, k++, "", chkFail);
        card.setBorder(new TitledBorder("Card details (sent to the payment gateway, never stored)"));

        buttons.add(btnCancel);
        buttons.add(btnPay);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        JPanel centre = new JPanel(new BorderLayout(6, 6));
        centre.add(form, BorderLayout.NORTH);
        centre.add(card, BorderLayout.CENTER);
        body.add(InputKit.topAnchored(centre), BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        comboEvent.addActionListener(e -> eventChanged());
        comboGroup.addActionListener(e -> reloadEvents());
        rbCard.addActionListener(e -> update());
        rbCash.addActionListener(e -> update());
        comboMonth.addActionListener(e -> update());
        comboYear.addActionListener(e -> update());
        for (JTextField f : new JTextField[]{txtEmail, txtPhone, txtCard, txtCvv}) InputKit.onChange(f, this::update);
        btnCancel.addActionListener(e -> goDashboard());
        btnPay.addActionListener(e -> pay());
        applyStyle();
        if (!controller.allowed()) {   // DEFINED IN: controller/EventRegistrationController.java -> EventRegistrationController.allowed()
            InputKit.setEnabledDeep(form, false);
            InputKit.setEnabledDeep(card, false);
            btnPay.setEnabled(false);
            Theme.setHint(lblHint, controller.blockedMessage(), false);   // DEFINED IN: controller/EventRegistrationController.java -> EventRegistrationController.blockedMessage()
        } else if (comboEvent.getItemCount() == 0) {
            InputKit.setEnabledDeep(form, false);
            InputKit.setEnabledDeep(card, false);
            btnPay.setEnabled(false);
            Theme.setHint(lblHint, "There are no events open for your registration.", false);
        } else update();
    }

    /** Events open for registration in the selected group. */
    private void reloadEvents() {
        comboEvent.removeAllItems();
        for (Event e : controller.events((Group) comboGroup.getSelectedItem())) comboEvent.addItem(e);   // DEFINED IN: controller/EventRegistrationController.java -> EventRegistrationController.events()
        comboEvent.setSelectedIndex(-1);
    }

    private void eventChanged() {
        Event e = (Event) comboEvent.getSelectedItem();
        txtDate.setText(e == null ? "" : e.eventDate.toString());
        txtFee.setText(e == null ? "" : controller.isFree(e) ? "Free" : "Rs. " + e.eventFee.toPlainString());   // DEFINED IN: controller/EventRegistrationController.java -> EventRegistrationController.isFree()
        update();
    }

    private int num(JComboBox<Integer> c) { return c.getSelectedItem() == null ? -1 : (Integer) c.getSelectedItem(); }

    private String method() { return rbCard.isSelected() ? Status.CARD : rbCash.isSelected() ? Status.CASH : null; }

    private String check() {
        return controller.check((Event) comboEvent.getSelectedItem(), method(), txtCard.getText(), num(comboMonth), num(comboYear), txtCvv.getText(), txtEmail.getText(), txtPhone.getText());   // DEFINED IN: controller/EventRegistrationController.java -> EventRegistrationController.check()
    }

    private void update() {
        Event e = (Event) comboEvent.getSelectedItem();
        boolean paid = e != null && !controller.isFree(e);   // DEFINED IN: controller/EventRegistrationController.java -> EventRegistrationController.isFree()
        rbCard.setEnabled(paid);
        rbCash.setEnabled(paid);
        InputKit.setEnabledDeep(card, paid && rbCard.isSelected());
        String hint = check();
        btnPay.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Register and pay'." : hint, hint == null);
    }

    private void pay() {
        Result res = controller.register((Event) comboEvent.getSelectedItem(), method(), txtCard.getText(), num(comboMonth), num(comboYear),   // DEFINED IN: controller/EventRegistrationController.java -> EventRegistrationController.register()
                txtCvv.getText(), txtEmail.getText(), txtPhone.getText(), chkFail.isSelected());
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "PAYMENT".equals(res.code) ? "Payment Failed" : "Registration Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JTextArea receipt = new JTextArea(res.message);
        receipt.setEditable(false);
        JOptionPane.showMessageDialog(this, receipt, "Registration Confirmed", JOptionPane.INFORMATION_MESSAGE);
        goDashboard();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblHint);
        Theme.primary(btnPay);
        finishLayout();
    }
}

