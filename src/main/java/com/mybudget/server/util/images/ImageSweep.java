package com.mybudget.server.util.images;

import java.time.Instant;
import java.util.List;
import java.util.Set;

// Which files of the image folder no row uses and are old enough to delete.
// A new upload is not used until its form is saved, so a file younger than the cutoff is kept:
// someone may still be filling in the form.
public final class ImageSweep {

    // a file in the image folder: its name and when it was last written
    public record StoredFile(String name, Instant modified) {
    }

    private ImageSweep() {
    }

    public static List<String> unused(List<StoredFile> files, Set<String> used, Instant cutoff) {
        return files.stream()
                .filter(f -> f.name() != null && !f.name().startsWith("."))
                .filter(f -> f.modified() != null && f.modified().isBefore(cutoff))
                .filter(f -> !used.contains(f.name()))
                .map(StoredFile::name)
                .sorted()
                .toList();
    }
}