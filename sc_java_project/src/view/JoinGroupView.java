package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import controller.JoinGroupController;
import model.Groups.Group;
import model.Result;
import model.Rules;
import model.Support.Access;
import model.Support.Session;
import model.Support.Status;
import model.Users.User;

/** Join Group. */
public class JoinGroupView extends FunctionPanel {
    private final JoinGroupController controller = new JoinGroupController();
    private final JPanel form = new JPanel(new GridBagLayout()), buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private final JTextField txtName = InputKit.readOnly(28), txtArea = InputKit.readOnly(28);
    private final JComboBox<Group> comboGroup = new JComboBox<>();
    private final JTextArea txtInfo = new JTextArea(3, 28);
    private final JRadioButton rbMember = new JRadioButton(JoinGroupController.ROLE_MEMBER, true),
            rbTeam = new JRadioButton("Apply for a Team Member position");
    private final JComboBox<String> comboTeam = new JComboBox<>(Status.TEAM_NAMES);
    private final JTextField txtEmail = InputKit.field(28, 60, Rules.EMAIL_TYPING), txtPhone = InputKit.field(28, 13, Rules.PHONE_TYPING);
    private final JButton btnJoin = new JButton("Join group"), btnCancel = new JButton("Cancel");
    private final JLabel lblHint = InputKit.hintLabel();

    public JoinGroupView() {
        super("Choose a group from your neighborhood and how you want to take part");
        User u = Session.current;
        txtName.setText(u.name);
        txtArea.setText(u.area == null ? "" : u.area.areaName);
        txtEmail.setText(u.hasEmail() ? u.getEmail() : "");
        txtPhone.setText(u.phoneNo);
        for (Group g : controller.groups()) comboGroup.addItem(g);   // DEFINED IN: controller/JoinGroupController.java -> JoinGroupController.groups()
        comboGroup.setSelectedIndex(-1);
        txtInfo.setEditable(false);
        ButtonGroup bg = new ButtonGroup();
        bg.add(rbMember);
        bg.add(rbTeam);
        comboTeam.setSelectedIndex(-1);
        boolean existingMember = Access.joinedMember(u);   // members joining one more group keep their role
        rbTeam.setEnabled(!existingMember);
        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(form, g, r++, "Name [system retrieved]:", txtName);
        InputKit.addRow(form, g, r++, "Neighborhood [system retrieved]:", txtArea);
        InputKit.addRow(form, g, r++, "Group* (from your neighborhood):", comboGroup);
        InputKit.addRow(form, g, r++, "Group information:", new JScrollPane(txtInfo));
        InputKit.addRow(form, g, r++, "Join as*:", rbMember);
        InputKit.addRow(form, g, r++, "", rbTeam);
        InputKit.addRow(form, g, r++, "Team*:", comboTeam);
        InputKit.addRow(form, g, r++, "Email (name@domain.com):", txtEmail);
        InputKit.addRow(form, g, r++, "Phone (+92 and 10 digits):", txtPhone);
        form.setBorder(new TitledBorder("Join details"));
        buttons.add(btnCancel);
        buttons.add(btnJoin);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(lblHint, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.CENTER);
        body.add(InputKit.topAnchored(form), BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);

        comboGroup.addActionListener(e -> {
            Group sel = (Group) comboGroup.getSelectedItem();
            txtInfo.setText(sel == null ? "" : sel.description + "\nMembers: " + sel.members.size() + " | Events: " + sel.events.size());
            update();
        });
        rbMember.addActionListener(e -> update());
        rbTeam.addActionListener(e -> update());
        comboTeam.addActionListener(e -> update());
        InputKit.onChange(txtEmail, this::update);
        InputKit.onChange(txtPhone, this::update);
        btnCancel.addActionListener(e -> goDashboard());
        btnJoin.addActionListener(e -> join());
        applyStyle();
        if (!controller.allowed()) {   // DEFINED IN: controller/JoinGroupController.java -> JoinGroupController.allowed()
            InputKit.setEnabledDeep(form, false);
            btnJoin.setEnabled(false);
            Theme.setHint(lblHint, controller.blockedMessage(), false);   // DEFINED IN: controller/JoinGroupController.java -> JoinGroupController.blockedMessage()
        } else if (comboGroup.getItemCount() == 0) {
            InputKit.setEnabledDeep(form, false);
            btnJoin.setEnabled(false);
            Theme.setHint(lblHint, "No active groups exist in your neighborhood yet.", false);
        } else update();
    }

    private void update() {
        comboTeam.setEnabled(rbTeam.isSelected() && rbTeam.isEnabled());
        String hint = controller.check((Group) comboGroup.getSelectedItem(), role(), (String) comboTeam.getSelectedItem(), txtEmail.getText(), txtPhone.getText());   // DEFINED IN: controller/JoinGroupController.java -> JoinGroupController.check()
        btnJoin.setEnabled(hint == null);
        Theme.setHint(lblHint, hint == null ? "Ready: click 'Join group'." : hint, hint == null);
    }

    private String role() { return rbTeam.isSelected() ? JoinGroupController.ROLE_TEAM : JoinGroupController.ROLE_MEMBER; }

    private void join() {
        Result res = controller.join((Group) comboGroup.getSelectedItem(), role(), (String) comboTeam.getSelectedItem(), txtEmail.getText(), txtPhone.getText());   // DEFINED IN: controller/JoinGroupController.java -> JoinGroupController.join()
        if (!res.ok) {
            JOptionPane.showMessageDialog(this, res.message, "Join Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, res.message, "Welcome to the group", JOptionPane.INFORMATION_MESSAGE);
        goDashboard();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.note(lblHint);
        Theme.primary(btnJoin);
        txtInfo.setBackground(Theme.FIELD_RO);
        finishLayout();
    }
}

