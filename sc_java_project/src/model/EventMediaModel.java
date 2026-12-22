package model;

import java.util.List;
import java.io.File;
import model.Events.Event;
import model.Events.Media;
import model.Support.Session;
import model.Users.GroupMember;
import model.Users.User;

/** EventMediaModel: the functions of one screen, one nested class each. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class EventMediaModel {
    /** View activity media: domain access. */
    public static class ViewEventMediaModel {
        // CALLED FROM: controller/EventMediaController.java -> ViewEventMediaController.events(); controller/EventMediaController.java -> ViewEventMediaController.load()
        public List<Event> events(User u) { return Session.facade.getAccessibleEvents(u); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getAccessibleEvents()
        // CALLED FROM: controller/EventMediaController.java -> ViewEventMediaController.load()
        public List<Media> media(Event e) { return Session.facade.getMedia(e); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getMedia()
    }


    /** Upload Media: domain access. Files are copied into the media directory and recorded in the database. */
    public static class UploadMediaModel {
        public GroupMember member() { return (GroupMember) Session.current; }
        // CALLED FROM: controller/EventMediaController.java -> UploadMediaController.events()
        public List<Event> events() { return Session.facade.getUploadableEvents(Session.current); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.getUploadableEvents()
        // CALLED FROM: controller/EventMediaController.java -> UploadMediaController.upload()
        public List<Media> upload(Event event, List<File> files) { return Session.facade.uploadMedia(Session.current, event, files); }   // DEFINED IN: model/EcoDriveFacade.java -> EcoDriveFacade.uploadMedia()
    }

}
