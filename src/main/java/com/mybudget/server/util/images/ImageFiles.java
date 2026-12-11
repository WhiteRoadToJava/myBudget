package com.mybudget.server.util.images;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;

// image checks that do not trust the name or type the browser sends
public final class ImageFiles {

    private ImageFiles() {
    }

    // the file's extension from its first bytes, or null when it is not an image we accept
    public static String extensionOf(byte[] head) {
        if (head == null || head.length < 3) return null;
        if (is(head, 0, 0xFF, 0xD8, 0xFF)) return "jpg";
        if (is(head, 0, 0x89, 'P', 'N', 'G')) return "png";
        if (text(head, 0, "GIF8")) return "gif";
        if (text(head, 0, "RIFF") && text(head, 8, "WEBP")) return "webp";
        if (text(head, 4, "ftyp") && (text(head, 8, "heic") || text(head, 8, "heix")
                || text(head, 8, "mif1") || text(head, 8, "msf1"))) return "heic";
        return null;
    }

    public static String contentType(String filename) {
        String name = filename.toLowerCase();
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".gif")) return "image/gif";
        if (name.endsWith(".webp")) return "image/webp";
        if (name.endsWith(".heic")) return "image/heic";
        return "image/jpeg";
    }

    // the file inside the folder, or null for a name that tries to leave it ("../x", "a/b")
    public static Path inside(Path folder, String filename) {
        if (filename == null || filename.isBlank()) return null;
        Path base = folder.toAbsolutePath().normalize();
        Path file = base.resolve(filename).normalize();
        return base.equals(file.getParent()) ? file : null;
    }

    // new files start with the owner's id
    public static String nameFor(String userId, String uuid, String extension) {
        return userId + "_" + uuid + "." + extension;
    }

    public static boolean namedFor(String filename, String userId) {
        return userId != null && filename.startsWith(userId + "_");
    }

    // the file name a transaction's image points to, or null when it has none
    // (the app sends { url: "", filename: "" } for "no image")
    public static String filenameOf(Map<String, String> image) {
        if (image == null) return null;
        String name = image.get("filename");
        return name == null || name.isBlank() ? null : name.trim();
    }

    // the old file when a change took it off the transaction (removed or replaced), else null
    public static String replaced(String before, Map<String, String> after) {
        if (before == null) return null;
        return before.equals(filenameOf(after)) ? null : before;
    }

    private static boolean is(byte[] head, int from, int... values) {
        if (head.length < from + values.length) return false;
        for (int i = 0; i < values.length; i++) {
            if ((head[from + i] & 0xFF) != values[i]) return false;
        }
        return true;
    }

    private static boolean text(byte[] head, int from, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.ISO_8859_1);
        if (head.length < from + bytes.length) return false;
        for (int i = 0; i < bytes.length; i++) {
            if (head[from + i] != bytes[i]) return false;
        }
        return true;
    }
}