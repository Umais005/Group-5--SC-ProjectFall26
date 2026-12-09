import java.util.List;

/** View activity media: only events of the user's group (or any event for the admin) can be opened. */
class ViewActivityMediaController {
    static final String EMPTY = "No media available for this activity.";
    private final ViewActivityMediaModel model = new ViewActivityMediaModel();

    ViewActivityMediaModel model() { return model; }

    boolean allowed() { return Access.inGroup(Session.current) || Access.admin(Session.current); }

    String blockedMessage() { return "Only group members and administrators can view activity media."; }

    List<Event> events() { return allowed() ? model.events(Session.current) : new java.util.ArrayList<>(); }

    Result load(Event e) {
        if (!allowed()) return Result.fail(blockedMessage());
        if (e == null) return Result.fail("Select an activity.");
        if (!model.events(Session.current).contains(e)) return Result.fail("You do not have access to this activity.");
        try {
            List<Media> list = model.media(e);
            return list.isEmpty() ? Result.ok(EMPTY, list) : Result.ok(list.size() + " item(s) found.", list);
        } catch (RuntimeException ex) {
            return Result.fail("Media is unavailable right now: " + ex.getMessage());
        }
    }

    String describe(Media m) {
        return m.mediaType + ": " + m.fileName + " | " + m.sizeKB + " KB | uploaded " + m.uploadDate
                + (m.uploader == null ? "" : " by " + m.uploader.name);
    }
}
