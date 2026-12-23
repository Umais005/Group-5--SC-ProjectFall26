package controller;

import javax.swing.JFrame;
import model.WelcomeModel;

/** Welcome screen controller: only decides where the user goes next. */
public class WelcomeController {
    private final WelcomeModel model = new WelcomeModel();
    // CALLED FROM: view/WelcomeView.java -> WelcomeView constructor
    public WelcomeModel model() { return model; }
    // CALLED FROM: view/WelcomeView.java -> WelcomeView constructor
    public void openLogin(JFrame from) { Navigator.login(from); }   // DEFINED IN: controller/Navigator.java -> Navigator.login()
    // CALLED FROM: view/WelcomeView.java -> WelcomeView constructor
    public void openSignUp(JFrame from) { Navigator.signUp(from); }   // DEFINED IN: controller/Navigator.java -> Navigator.signUp()
    // CALLED FROM: view/WelcomeView.java -> WelcomeView constructor
    public void exit(JFrame from) {
        JFrame shown = from instanceof view.BaseFrame ? ((view.BaseFrame) from).shell() : from;   // the window that is really on screen
        shown.dispose();
        System.exit(0);
    }
}

