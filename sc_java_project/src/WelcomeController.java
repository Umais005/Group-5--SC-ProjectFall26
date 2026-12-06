import javax.swing.JFrame;

/** Welcome screen controller: only decides where the user goes next. */
class WelcomeController {
    private final WelcomeModel model = new WelcomeModel();

    WelcomeModel model() { return model; }

    void openLogin(JFrame from) { Navigator.login(from); }

    void openSignUp(JFrame from) { Navigator.signUp(from); }

    void exit(JFrame from) { from.dispose(); }
}
