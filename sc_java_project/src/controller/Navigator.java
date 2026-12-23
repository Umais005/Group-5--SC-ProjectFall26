package controller;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import model.Support.Access;
import model.Support.Session;
import model.Users.User;
import view.MyGroupsView;
import view.BaseFrame;
import view.ScreenFrame;
import view.AddAreaView;
import view.CreateScheduleView;
import view.DashboardView;
import view.DeleteEventView;
import view.EditEventDetailsView;
import view.EditGroupDetailsView;
import view.EstablishEventFrameworkView;
import view.EventRegistrationView;
import view.EventValidationView;
import view.FunctionPanel;
import view.GroupEstablishmentRequestView;
import view.JoinGroupView;
import view.LeaderBoardView;
import view.LockInactiveGroupsView;
import view.LoginView;
import view.RequestGroupUnlockView;
import view.RetireGroupView;
import view.ReviewGroupRequestsView;
import view.ReviewMemberReportsView;
import view.ScreenFunction;
import view.ScreenSpec;
import view.SignUpView;
import view.SubmitEventReportView;
import view.SubmitMemberReportView;
import view.UploadMediaView;
import view.ViewEventMediaView;
import view.ViewPastEventsView;
import view.ViewPastGroupsView;
import view.ViewScheduleView;
import view.WelcomeView;

/** Links all screens together: one window is shown at a time. */
public final class Navigator {
    private Navigator() { }

    /**
     * The dashboard list. One entry = one screen; its functions become tabs. Names are Title Case and short.
     * To add a use case: create its View/Model/Controller and add one fn(...) line here.
     */
    public static final List<ScreenSpec> SCREENS = new ArrayList<>();

    private static ScreenFunction fn(String name, String who, Predicate<User> allowed, Supplier<FunctionPanel> create) {
        return new ScreenFunction(name, who, allowed, create);
    }

    static {
        SCREENS.add(new ScreenSpec("Event Schedule", "View the timetable of an event or add entries to it",
                fn("View Schedule", "Group Leader, Team Member or Group Member", Access::inGroup, ViewScheduleView::new),
                fn("Create Schedule", "Group Leader with an active group", Access::activeLeader, CreateScheduleView::new)));
        SCREENS.add(new ScreenSpec("Event Management", "Plan, change, delete and report the events of your group",
                fn("Establish Event Framework", "Group Leader with an active group", Access::activeLeader, EstablishEventFrameworkView::new),
                fn("Edit Event Details", "Group Leader with an active group", Access::activeLeader, EditEventDetailsView::new),
                fn("Delete Event", "Group Leader with an active group", Access::activeLeader, DeleteEventView::new),
                fn("Submit Event Report", "Group Leader with an active group", Access::activeLeader, SubmitEventReportView::new)));
        SCREENS.add(new ScreenSpec("Event Registration", "Register for an event of your group and pay the fee",
                fn("Event Registration", "Group Member", Access::plainMember, EventRegistrationView::new)));
        SCREENS.add(new ScreenSpec("Event Media", "Browse and upload the photos and videos of events",
                fn("View Event Media", "Group members and Site Admin", u -> Access.inGroup(u) || Access.admin(u), ViewEventMediaView::new),
                fn("Upload Media", "Team Member", Access::reportingMember, UploadMediaView::new)));
        SCREENS.add(new ScreenSpec("Member Reports", "Write your report on an event or review the reports of your team",
                fn("Submit Member Report", "Team Member", Access::reportingMember, SubmitMemberReportView::new),
                fn("Review Member Reports", "Group Leader with an active group", Access::activeLeader, ReviewMemberReportsView::new)));
        SCREENS.add(new ScreenSpec("Group Management", "Look after your group - or ask for one",
                fn("Edit Group Details", "Group Leader of a group", Access::leaderWithGroup, EditGroupDetailsView::new),
                fn("Retire Group", "Group Leader of a group", Access::leaderWithGroup, RetireGroupView::new),
                fn("Request Group Unlock", "Group Leader of a locked group", Access::lockedLeader, RequestGroupUnlockView::new),
                fn("Group Establishment Request", "Group Leader without a group", Access::leaderWithoutGroup, GroupEstablishmentRequestView::new)));
        SCREENS.add(new ScreenSpec("Group Administration", "Approve requests, lock inactive groups and add neighborhoods",
                fn("Review Group Requests", "Site Admin", Access::admin, ReviewGroupRequestsView::new),
                fn("Lock Inactive Groups", "Site Admin", Access::admin, LockInactiveGroupsView::new),
                fn("Add Area", "Site Admin", Access::admin, AddAreaView::new)));
        SCREENS.add(new ScreenSpec("Event Validation", "Validate the event reports sent by group leaders",
                fn("Event Validation", "Site Admin", Access::admin, EventValidationView::new)));
        SCREENS.add(new ScreenSpec("Leader Board", "See where your group stands",
                fn("Leader Board", "Members of a group", Access::inGroup, LeaderBoardView::new)));
        SCREENS.add(new ScreenSpec("Groups", "See the groups you belong to, choose the active one, or join another group of your area",
                fn("My Groups", "Group Members and Team Members", Access::joinedMember, MyGroupsView::new),
                fn("Join Group", "Registered users without a group, Group Members and Team Members", Access::canJoin, JoinGroupView::new)));
        SCREENS.add(new ScreenSpec("View Past Events", "History of events that have ended",
                fn("View Past Events", "Every registered user", Access::loggedIn, ViewPastEventsView::new)));
        SCREENS.add(new ScreenSpec("View Past Groups", "History of groups that have been retired",
                fn("View Past Groups", "Every registered user", Access::loggedIn, ViewPastGroupsView::new)));
    }
    // CALLED FROM: controller/DashboardController.java -> DashboardController.open()
    public static void show(javax.swing.JFrame current, javax.swing.JFrame next) {
        if (current instanceof BaseFrame) current = ((BaseFrame) current).shell();   // the window that is really on screen
        if (current instanceof BaseFrame && next instanceof BaseFrame) {
            ((BaseFrame) current).adopt((BaseFrame) next);   // every screen switches inside the same window
            return;
        }
        next.setVisible(true);
        if (current != null) current.dispose();
    }
    // CALLED FROM: controller/DashboardController.java -> DashboardController.logout(); controller/LoginController.java -> LoginController.back(); controller/SignUpController.java -> SignUpController.back(); view/ScreenFrame.java -> ScreenFrame constructor
    public static void welcome(javax.swing.JFrame from) { show(from, new WelcomeView()); }
    // CALLED FROM: controller/SignUpController.java -> SignUpController.openLogin(); controller/WelcomeController.java -> WelcomeController.openLogin()
    public static void login(javax.swing.JFrame from) { show(from, new LoginView()); }
    // CALLED FROM: controller/LoginController.java -> LoginController.openSignUp(); controller/WelcomeController.java -> WelcomeController.openSignUp()
    public static void signUp(javax.swing.JFrame from) { show(from, new SignUpView()); }
    // CALLED FROM: controller/LoginController.java -> LoginController.openDashboard(); view/FunctionPanel.java -> FunctionPanel.goDashboard(); view/ScreenFrame.java -> ScreenFrame constructor
    public static void dashboard(javax.swing.JFrame from) {
        if (Session.current == null) welcome(from);
        else show(from, new DashboardView());
    }
}

