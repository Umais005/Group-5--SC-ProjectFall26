package model;

import model.Support.Session;

/** Welcome screen domain data: platform description and a few live figures from the facade. */
public class WelcomeModel {
    public String title() { return "Welcome to Eco Drive"; }

    public String description() {
        return "Organize neighborhood tree plantations and cleanups, join local eco-groups, "
                + "and track your community's environmental impact.";
    }

    public String statistics() {
        EcoDriveFacade f = Session.facade;
        return f.countGroups() + " groups  |  " + f.countEvents() + " events  |  " + f.countUsers() + " members";
    }
}

