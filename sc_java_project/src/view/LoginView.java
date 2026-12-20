package view;

import javax.swing.*;
import java.awt.*;
import controller.LoginController;
import model.Result;
import model.Rules;

/** Login screen. */
public class LoginView extends CardFrame {
    private final LoginController controller = new LoginController();
    private final JLabel lblTitle = new JLabel("Login"), lblId = new JLabel("Email or phone number:"),
            lblPw = new JLabel("Password:"), lblHint = InputKit.hintLabel();
    private final JTextField txtId = InputKit.field(20, 50, Rules.LOGIN_TYPING);
    private final JPasswordField txtPw = InputKit.password(20, 30);
    private final JButton btnLogin = new JButton("Login"), btnSignUp = new JButton("Sign Up"),
            btnHelp = new JButton("Help"), btnBack = new JButton("Back");
    private final JPanel form = new JPanel(new GridLayout(4, 1, 0, 6)), secondary = new JPanel(new GridLayout(1, 3, 10, 0));

    public LoginView() {
        super("Login", 440, 500);
        lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblHint.setAlignmentX(Component.CENTER_ALIGNMENT);
        form.setMaximumSize(new Dimension(350, 150));
        form.add(lblId);
        form.add(txtId);
        form.add(lblPw);
        form.add(txtPw);
        btnLogin.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnLogin.setMaximumSize(new Dimension(350, 42));
        secondary.setMaximumSize(new Dimension(350, 38));
        secondary.add(btnSignUp);
        secondary.add(btnHelp);
        secondary.add(btnBack);

        card.add(lblTitle);
        card.add(Box.createRigidArea(new Dimension(0, 22)));
        card.add(form);
        card.add(Box.createRigidArea(new Dimension(0, 8)));
        card.add(lblHint);
        card.add(Box.createRigidArea(new Dimension(0, 14)));
        card.add(btnLogin);
        card.add(Box.createRigidArea(new Dimension(0, 12)));
        card.add(secondary);

        Runnable update = () -> {
            String hint = controller.check(txtId.getText(), new String(txtPw.getPassword()));   // DEFINED IN: controller/LoginController.java -> LoginController.check()
            btnLogin.setEnabled(hint == null);
            Theme.setHint(lblHint, hint == null ? "Ready: click Login." : hint, hint == null);
        };
        InputKit.onChange(txtId, update);
        InputKit.onChange(txtPw, update);
        btnLogin.addActionListener(e -> doLogin());
        txtPw.addActionListener(e -> { if (btnLogin.isEnabled()) doLogin(); });
        btnSignUp.addActionListener(e -> controller.openSignUp(this));   // DEFINED IN: controller/LoginController.java -> LoginController.openSignUp()
        btnBack.addActionListener(e -> controller.back(this));   // DEFINED IN: controller/LoginController.java -> LoginController.back()
        btnHelp.addActionListener(e -> {
            JTextArea t = new JTextArea(controller.help());   // DEFINED IN: controller/LoginController.java -> LoginController.help()
            t.setEditable(false);
            t.setFont(new Font("Monospaced", Font.PLAIN, 12));
            JOptionPane.showMessageDialog(this, t, "Help - demo accounts", JOptionPane.INFORMATION_MESSAGE);
        });
        applyStyle();
        update.run();
    }

    private void doLogin() {
        Result r = controller.login(this, txtId.getText(), new String(txtPw.getPassword()));   // DEFINED IN: controller/LoginController.java -> LoginController.login()
        if (!r.ok) {
            JOptionPane.showMessageDialog(this, r.message, "Login Failed", JOptionPane.ERROR_MESSAGE);
            txtPw.setText("");
            return;
        }
        JOptionPane.showMessageDialog(this, r.message, "Success", JOptionPane.INFORMATION_MESSAGE);
        controller.openDashboard(this);   // DEFINED IN: controller/LoginController.java -> LoginController.openDashboard()
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        Theme.title(lblTitle);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 28));
        Theme.note(lblHint);
        Theme.primary(btnLogin);
        Theme.apply(lblTitle);
        Theme.apply(lblHint);
        Theme.apply(form);
        Theme.apply(btnLogin);
        Theme.apply(secondary);
    }
}

