import java.util.List;

/** View activity media: domain access. */
class ViewActivityMediaModel {
    List<Event> events(User u) { return Session.facade.getAccessibleEvents(u); }

    List<Media> media(Event e) { return Session.facade.getMedia(e); }
}
