/** Welcome screen domain data: platform description and a few live figures from the facade. */
class WelcomeModel {
    String title() { return "Welcome to Eco Drive"; }

    String description() {
        return "Organize neighborhood tree plantations and cleanups, join local eco-groups, "
                + "and track your community's environmental impact.";
    }

    String statistics() {
        EcoDriveFacade f = Session.facade;
        return f.countGroups() + " groups  |  " + f.countEvents() + " events  |  " + f.countUsers() + " members";
    }
}
