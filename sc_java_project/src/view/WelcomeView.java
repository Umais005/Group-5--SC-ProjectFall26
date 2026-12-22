package view;

import javax.swing.*;
import java.awt.*;
import controller.WelcomeController;

/** Welcome screen: login and sign up options. */
public class WelcomeView extends CardFrame {
    private final WelcomeController controller = new WelcomeController();
    private final JLabel lblTitle = new JLabel(), lblDesc = new JLabel(), lblStats = new JLabel();
    private final JButton btnLogin = new JButton("Login"), btnSignUp = new JButton("Sign Up"), btnExit = new JButton("Exit");
    private final JPanel secondary = new JPanel(new GridLayout(1, 2, 15, 0));

    public WelcomeView() {
        super("Welcome", 440, 440);
        lblTitle.setText(controller.model().title());   // DEFINED IN: controller/WelcomeController.java -> WelcomeController.model()
        lblDesc.setText("<html><div style='text-align: center; width: 280px;'>" + controller.model().description() + "</div></html>");   // DEFINED IN: controller/WelcomeController.java -> WelcomeController.model()
        lblStats.setText(controller.model().statistics());   // DEFINED IN: controller/WelcomeController.java -> WelcomeController.model()
        for (JComponent c : new JComponent[]{lblTitle, lblDesc, lblStats, btnLogin, secondary}) c.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnLogin.setMaximumSize(new Dimension(350, 44));
        secondary.setMaximumSize(new Dimension(350, 40));
        secondary.add(btnSignUp);
        secondary.add(btnExit);

        card.add(lblTitle);
        card.add(Box.createRigidArea(new Dimension(0, 14)));
        card.add(lblDesc);
        card.add(Box.createRigidArea(new Dimension(0, 18)));
        card.add(lblStats);
        card.add(Box.createRigidArea(new Dimension(0, 30)));
        card.add(btnLogin);
        card.add(Box.createRigidArea(new Dimension(0, 14)));
        card.add(secondary);

        btnLogin.addActionListener(e -> controller.openLogin(this));   // DEFINED IN: controller/WelcomeController.java -> WelcomeController.openLogin()
        btnSignUp.addActionListener(e -> controller.openSignUp(this));   // DEFINED IN: controller/WelcomeController.java -> WelcomeController.openSignUp()
        btnExit.addActionListener(e -> controller.exit(this));   // DEFINED IN: controller/WelcomeController.java -> WelcomeController.exit()
        applyStyle();
    }

    // ===================================================================== STYLING
    private void applyStyle() {
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 30));
        lblTitle.setForeground(Theme.DARK);
        lblDesc.setFont(Theme.BASE);
        lblDesc.setForeground(new Color(60, 80, 60));
        Theme.note(lblStats);
        Theme.primary(btnLogin);
        Theme.apply(lblStats);
        Theme.apply(btnLogin);
        Theme.apply(secondary);
    }
}

