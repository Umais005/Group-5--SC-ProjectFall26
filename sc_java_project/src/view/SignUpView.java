package view;

import javax.swing.*;
import java.awt.*;
import controller.SignUpController;
import model.Groups.Area;
import model.Groups.Group;
import model.Result;
import model.Rules;
import model.Support.Status;

/** Sign up screen. */
public class SignUpView extends CardFrame {
    private final SignUpController controller = new SignUpController();
    private final JLabel lblTitle = new JLabel("Create your account"), lblHint = InputKit.hintLabel();
    private final JTextField txtName = InputKit.field(18, 50, Rules.PERSON_TYPING);
    private final JTextField txtEmail = InputKit.field(18, 50, Rules.EMAIL_TYPING);
    private final JTextField txtPhone = InputKit.field(18, 13, Rules.PHONE_TYPING);
    private final JComboBox<Area> comboArea = new JComboBox<>();
    private final JPasswordField txtPw = InputKit.password(18, 30), txtConfirm = InputKit.password(18, 30);
    // role options (account type) - the group / team choices are only enabled for the member roles
    private final JComboBox<String> comboRole = new JComboBox<>(SignUpController.ROLE_LABELS);
    private final JComboBox<Group> comboGroup = new JComboBox<>();
    private final JComboBox<String> comboTeam = new JComboBox<>(Status.TEAM_NAMES);
    private final JButton btnCreate = new JButton("Sign Up"), btnLogin = new JButton("I have an account"), btnBack = new JButton("Back");
    private final JPanel form = new JPanel(new GridBagLayout()), buttons = new JPanel(new GridLayout(1, 3, 10, 0));

    public SignUpView() {
        super("Sign Up", 700, 650);
        for (Area a : controller.model().areas()) comboArea.addItem(a);   // DEFINED IN: controller/SignUpController.java -> SignUpController.model()
        comboArea.setSelectedIndex(-1);
        comboTeam.setSelectedIndex(-1);

        GridBagConstraints g = InputKit.gbc();
        int r = 0;
        InputKit.addRow(form, g, r++, "Full name* (letters only):", txtName);
        InputKit.addRow(form, g, r++, "Email (or phone below):", txtEmail);
        InputKit.addRow(form, g, r++, "Phone (+92XXXXXXXXXX):", txtPhone);
        InputKit.addRow(form, g, r++, "Neighborhood*:", comboArea);
        InputKit.addRow(form, g, r++, "Register as*:", comboRole);
        InputKit.addRow(form, g, r++, "Group (member roles):", comboGroup);
        InputKit.addRow(form, g, r++, "Team (team member):", comboTeam);
        InputKit.addRow(form, g, r++, "Password* (8+, Aa1):", txtPw);
        InputKit.addRow(form, g, r++, "Confirm password*:", txtConfirm);
        buttons.add(btnCreate);
        buttons.add(btnLogin);
        buttons.add(btnBack);

        lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblHint.setAlignmentX(Component.CENTER_ALIGNMENT);
        form.setAlignmentX(Component.CENTER_ALIGNMENT);
        buttons.setAlignmentX(Component.CENTER_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(600, 40));
        card.add(lblTitle);
        card.add(Box.createRigidArea(new Dimension(0, 12)));
        card.add(form);
        card.add(Box.createRigidArea(new Dimension(0, 6)));
        card.add(lblHint);
        card.add(Box.createRigidArea(new Dimension(0, 12)));
        card.add(buttons);

        Runnable update = () -> {
            String hint = controller.check(txtName.getText(), txtEmail.getText(), txtPhone.getText(),   // DEFINED IN: controller/SignUpController.java -> SignUpController.check()
                    (Area) comboArea.getSelectedItem(), new String(txtPw.getPassword()), new String(txtConfirm.getPassword()),
                    role(), (Group) comboGroup.getSelectedItem(), (String) comboTeam.getSelectedItem());
            comboArea.setEnabled(SignUpController.needsArea(role()));
            comboGroup.setEnabled(SignUpController.joinsGroup(role()));
            comboTeam.setEnabled(Status.R_TEAM.equals(role()));
            btnCreate.setEnabled(hint == null);
            Theme.setHint(lblHint, hint == null ? "All inputs are valid. Click Sign Up." : hint, hint == null);
        };
        for (JTextField f : new JTextField[]{txtName, txtEmail, txtPhone, txtPw, txtConfirm}) InputKit.onChange(f, update);
        comboArea.addActionListener(e -> {
            comboGroup.removeAllItems();
            Area a = (Area) comboArea.getSelectedItem();
            if (a != null) for (Group grp : controller.model().groupsIn(a)) comboGroup.addItem(grp);   // DEFINED IN: controller/SignUpController.java -> SignUpController.model()
            comboGroup.setSelectedIndex(-1);
            update.run();
        });
        comboRole.addActionListener(e -> update.run());
        comboGroup.addActionListener(e -> update.run());
        comboTeam.addActionListener(e -> update.run());
        btnCreate.addActionListener(e -> {
            Result res = controller.signUp(txtName.getText(), txtEmail.getText(), txtPhone.getText(),   // DEFINED IN: controller/SignUpController.java -> SignUpController.signUp()
                    (Area) comboArea.getSelectedItem(), new String(txtPw.getPassword()),
                    new String(txtConfirm.getPassword()), role(), (Group) comboGroup.getSelectedItem(), (String) comboTeam.getSelectedItem());
            if (!res.ok) {
                JOptionPane.showMessageDialog(this, res.message, "Sign Up Failed", JOptionPane.ERROR_MESSAGE);
                return;
            }
            JOptionPane.showMessageDialog(this, res.message, "Account Created", JOptionPane.INFORMATION_MESSAGE);
            controller.openLogin(this);   // DEFINED IN: controller/SignUpController.java -> SignUpController.openLogin()
        });
        btnLogin.addActionListener(e -> controller.openLogin(this));   // DEFINED IN: controller/SignUpController.java -> SignUpController.openLogin()
        btnBack.addActionListener(e -> controller.back(this));   // DEFINED IN: controller/SignUpController.java -> SignUpController.back()
        applyStyle();
        update.run();
    }

    private String role() { return SignUpController.ROLES[comboRole.getSelectedIndex()]; }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.title(lblTitle);
        Theme.note(lblHint);
        Theme.primary(btnCreate);
        Theme.apply(lblTitle);
        Theme.apply(lblHint);
        Theme.apply(form);
        Theme.apply(buttons);
    }
}

