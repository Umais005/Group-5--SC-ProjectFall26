package model;

import model.Support.Session;
import model.Users.User;

/** Login domain access: authenticates against the facade and starts the session. */
public class LoginModel {
    // CALLED FROM: controller/LoginController.java -> LoginController.login()
    public User authenticate(String identifier, String password) {
        return Session.facade.authenticate(identifier, password);   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.authenticate()
    }
    // CALLED FROM: controller/LoginController.java -> LoginController.login()
    public void startSession(User user) { Session.current = user; }
}

