package model;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import model.Events.Event;
import model.Events.Media;
import model.Support.Status;

/**
 * File side of "Upload Media": uploaded photos and videos are copied into the media directory
 * (media/event_&lt;id&gt;/ next to the program); the database keeps the name, type, size and the relative path.
 */
public final class MediaStorage {
    public static final String ROOT = "media";
    public static final long MAX_PHOTO_BYTES = 10L * 1024 * 1024, MAX_VIDEO_BYTES = 200L * 1024 * 1024;
    public static final String[] PHOTO_EXT = {"jpg", "jpeg", "png", "gif"}, VIDEO_EXT = {"mp4", "mov", "avi", "mkv"};

    /** A file that has been copied into the media directory. */
    public static final class Stored {
        public final String fileName, relativePath, mediaType;
        public final int sizeKB;
        public Stored(String fileName, String relativePath, String mediaType, int sizeKB) {
            this.fileName = fileName;
            this.relativePath = relativePath;
            this.mediaType = mediaType;
            this.sizeKB = sizeKB;
        }
    }

    private MediaStorage() { }

    public static String extensionOf(File f) {
        String n = f.getName().toLowerCase();
        int dot = n.lastIndexOf('.');
        return dot < 0 ? "" : n.substring(dot + 1);
    }

    /** Photo, Video, or null when the extension is not accepted. */
    public static String typeOf(File f) {
        String ext = extensionOf(f);
        for (String x : PHOTO_EXT) if (x.equals(ext)) return Status.PHOTO;
        for (String x : VIDEO_EXT) if (x.equals(ext)) return Status.VIDEO;
        return null;
    }

    public static String safeName(String name) {
        String s = name.replaceAll("[^A-Za-z0-9._-]", "_");
        return s.length() > 90 ? s.substring(s.length() - 90) : s;
    }

    /** Copies the file into media/event_ID/ under a unique name; throws RuntimeException when the copy fails. */
    public static Stored store(File source, Event event) {
        String type = typeOf(source);
        if (type == null) throw new IllegalArgumentException("Unsupported file type: " + source.getName());
        try {
            Path dir = Paths.get(ROOT, "event_" + event.eventID);
            Files.createDirectories(dir);
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));
            String name = stamp + "_" + safeName(source.getName());
            Path target = dir.resolve(name);
            Files.copy(source.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
            int kb = (int) Math.max(1, (Files.size(target) + 1023) / 1024);
            return new Stored(safeName(source.getName()), target.toString().replace('\\', '/'), type, kb);
        } catch (IOException e) {
            throw new IllegalStateException("The file could not be copied to the media directory: " + e.getMessage(), e);
        }
    }

    public static void delete(Stored s) {
        try { Files.deleteIfExists(Paths.get(s.relativePath)); } catch (IOException ignored) { /* best effort clean-up */ }
    }

    /** The stored copy of a media item, or null for sample records without a file. */
    public static File fileOf(Media m) {
        if (m.filePath == null || m.filePath.isEmpty()) return null;
        File f = new File(m.filePath);
        return f.isFile() ? f : null;
    }
}

