import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** One dashboard entry: named exactly after the use case. */
final class UseCase {
    final String name, who;
    final Predicate<User> allowed;
    final Supplier<ScreenFrame> screen;

    UseCase(String name, String who, Predicate<User> allowed, Supplier<ScreenFrame> screen) {
        this.name = name;
        this.who = who;
        this.allowed = allowed;
        this.screen = screen;
    }
}

/** Links all screens together: one window is shown at a time. */
final class Navigator {
    private Navigator() { }

    static final List<UseCase> USE_CASES = new ArrayList<>();

    static {
        USE_CASES.add(new UseCase("Establish a framework for an event", "Group Leader with an active group",
                Access::activeLeader, EstablishFrameworkView::new));
        USE_CASES.add(new UseCase("View event schedule", "Group Leader, Team Member or Group Member",
                Access::inGroup, ViewScheduleView::new));
        USE_CASES.add(new UseCase("Validate and review events", "Site Admin",
                Access::admin, ReviewEventsView::new));
        USE_CASES.add(new UseCase("View leader board", "Members of a group",
                Access::inGroup, ViewLeaderBoardView::new));
        USE_CASES.add(new UseCase("Join Group", "Registered user who is not in a group yet",
                Access::plainUser, JoinGroupView::new));
        USE_CASES.add(new UseCase("Submit member report", "Team Member",
                Access::teamMember, SubmitMemberReportView::new));
        USE_CASES.add(new UseCase("View Activity Media", "Group members and Site Admin",
                u -> Access.inGroup(u) || Access.admin(u), ViewActivityMediaView::new));
        USE_CASES.add(new UseCase("Request for Group Establishment", "Group Leader without a group",
                Access::leaderWithoutGroup, GroupRequestView::new));
        USE_CASES.add(new UseCase("Registration for an event", "Group Member",
                Access::inGroup, EventRegistrationView::new));
        USE_CASES.add(new UseCase("Review Team Member Report", "Group Leader",
                Access::activeLeader, ReviewTeamMemberReportView::new));
        USE_CASES.add(new UseCase("Create a Schedule for event", "Group Leader",
                Access::activeLeader, CreateScheduleView::new));
    }

    static void show(javax.swing.JFrame current, javax.swing.JFrame next) {
        next.setVisible(true);
        if (current != null) current.dispose();
    }

    static void welcome(javax.swing.JFrame from) { show(from, new WelcomeView()); }
    static void login(javax.swing.JFrame from) { show(from, new LoginView()); }
    static void signUp(javax.swing.JFrame from) { show(from, new SignUpView()); }

    static void dashboard(javax.swing.JFrame from) {
        if (Session.current == null) welcome(from);
        else show(from, new DashboardView());
    }
}
