/** Login domain access: authenticates against the facade and starts the session. */
class LoginModel {
    User authenticate(String identifier, String password) {
        return Session.facade.authenticate(identifier, password);
    }

    void startSession(User user) { Session.current = user; }

    String demoAccounts() {
        return "Demo accounts (email / password):\n"
                + "Group Leader      ali.khan@example.com / Leader@123\n"
                + "Group Member      sara.ahmed@example.com / Member@123\n"
                + "Team Member       zainab.tariq@example.com / Team@1234\n"
                + "Site Admin        hassan.raza@example.com / Admin@123\n"
                + "User (no group)   omar.farooq@example.com / Resident@123\n"
                + "Leader (no group) hira.malik@example.com / NewLead@123";
    }
}
