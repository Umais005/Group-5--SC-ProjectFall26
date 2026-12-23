package controller;

import java.util.List;
import java.io.File;
import java.util.ArrayList;
import model.EventMediaModel.UploadMediaModel;
import model.EventMediaModel.ViewEventMediaModel;
import model.Events.Event;
import model.Events.Media;
import model.MediaStorage;
import model.Result;
import model.Support.Access;
import model.Support.Session;
import model.Support.Status;

/** EventMediaController: the functions of one screen, one nested class each. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class EventMediaController {
    /** View activity media: only events of the user's group (or any event for the admin) can be opened. */
    public static class ViewEventMediaController {
        public static final String EMPTY = "No media available for this activity.";
        private final ViewEventMediaModel model = new ViewEventMediaModel();

        public ViewEventMediaModel model() { return model; }
        // CALLED FROM: view/ViewEventMediaView.java -> ViewEventMediaView constructor
        public boolean allowed() { return Access.inGroup(Session.current) || Access.admin(Session.current); }
        // CALLED FROM: view/ViewEventMediaView.java -> ViewEventMediaView constructor
        public String blockedMessage() { return "Only group members and administrators can view activity media."; }
        // CALLED FROM: view/ViewEventMediaView.java -> ViewEventMediaView constructor
        public List<Event> events() { return allowed() ? model.events(Session.current) : new java.util.ArrayList<>(); }   // DEFINED IN: model/EventMediaModel.java -> ViewEventMediaModel.events()
        // CALLED FROM: view/ViewEventMediaView.java -> ViewEventMediaView constructor
        public Result load(Event e) {
            if (!allowed()) return Result.fail(blockedMessage());
            if (e == null) return Result.fail("Select an activity.");
            if (!model.events(Session.current).contains(e)) return Result.fail("You do not have access to this activity.");   // DEFINED IN: model/EventMediaModel.java -> ViewEventMediaModel.events()
            try {
                List<Media> list = model.media(e);   // DEFINED IN: model/EventMediaModel.java -> ViewEventMediaModel.media()
                return list.isEmpty() ? Result.ok(EMPTY, list) : Result.ok(list.size() + " item(s) found.", list);
            } catch (RuntimeException ex) {
                return Result.fail("Media is unavailable right now: " + ex.getMessage());
            }
        }
        // CALLED FROM: view/ViewEventMediaView.java -> ViewEventMediaView constructor
        public String describe(Media m) {
            return m.mediaType + ": " + m.fileName + " | " + m.sizeKB + " KB | uploaded " + m.uploadDate
                    + (m.uploader == null ? "" : " by " + m.uploader.name);
        }
    }


    /** Upload Media: validates the chosen files before anything is copied (type, size, readable, no duplicates). */
    public static class UploadMediaController {
        public static final int MAX_FILES = 10;
        private final UploadMediaModel model = new UploadMediaModel();
        // CALLED FROM: view/UploadMediaView.java -> UploadMediaView constructor
        public boolean allowed() { return Access.reportingMember(Session.current); }
        // CALLED FROM: view/UploadMediaView.java -> UploadMediaView constructor
        public String blockedMessage() { return "Only Team Members can upload media."; }
        // CALLED FROM: view/UploadMediaView.java -> UploadMediaView constructor
        public List<Event> events() { return allowed() ? model.events() : new ArrayList<Event>(); }   // DEFINED IN: model/EventMediaModel.java -> UploadMediaModel.events()

        /** Null when the file may be added to the list, otherwise the reason. */
        // CALLED FROM: view/UploadMediaView.java -> UploadMediaView constructor
        public String fileProblem(File f, List<File> already) {
            if (f == null || !f.isFile() || !f.canRead()) return "'" + (f == null ? "" : f.getName()) + "' cannot be read.";
            String type = MediaStorage.typeOf(f);
            if (type == null) return "'" + f.getName() + "' is not accepted. Use jpg, jpeg, png, gif, mp4, mov, avi or mkv.";
            long max = Status.VIDEO.equals(type) ? MediaStorage.MAX_VIDEO_BYTES : MediaStorage.MAX_PHOTO_BYTES;
            if (f.length() == 0) return "'" + f.getName() + "' is empty.";
            if (f.length() > max) return "'" + f.getName() + "' is too large (photos up to 10 MB, videos up to 200 MB).";
            for (File x : already) if (x.getAbsoluteFile().equals(f.getAbsoluteFile())) return "'" + f.getName() + "' is already in the list.";
            if (already.size() >= MAX_FILES) return "At most " + MAX_FILES + " files can be uploaded at once.";
            return null;
        }
        // CALLED FROM: view/UploadMediaView.java -> UploadMediaView constructor
        public String check(Event e, List<File> files) {
            if (!allowed()) return blockedMessage();
            if (e == null) return "Next: select the event.";
            if (files.isEmpty()) return "Next: add at least one photo or video.";
            return null;
        }
        // CALLED FROM: view/UploadMediaView.java -> UploadMediaView constructor
        public Result upload(Event e, List<File> files) {
            String problem = check(e, files);
            if (problem != null) return Result.fail(problem);
            for (File f : files) {
                String p = fileProblem(f, new ArrayList<File>());
                if (p != null) return Result.fail(p);
            }
            try {
                List<Media> saved = model.upload(e, files);   // DEFINED IN: model/EventMediaModel.java -> UploadMediaModel.upload()
                return Result.ok(saved.size() + " file(s) were uploaded to the media directory for '" + e.eventName + "'.");
            } catch (RuntimeException ex) {
                return Result.fail(ex.getMessage());
            }
        }
    }

}
