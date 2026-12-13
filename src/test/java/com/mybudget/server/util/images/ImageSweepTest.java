package com.mybudget.server.util.images;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ImageSweepTest {

    private static final Instant NOW = Instant.parse("2026-12-10T03:30:00Z");
    private static final Instant CUTOFF = NOW.minus(Duration.ofDays(1));

    private static ImageSweep.StoredFile file(String name, Duration age) {
        return new ImageSweep.StoredFile(name, NOW.minus(age));
    }

    @Test
    void deletesOldFilesNoRowUses() {
        List<ImageSweep.StoredFile> files = List.of(
                file("u1_old-unused.jpg", Duration.ofDays(3)),
                file("u1_old-used.jpg", Duration.ofDays(3)),
                file("u1_new-unused.jpg", Duration.ofHours(2)));
        assertEquals(List.of("u1_old-unused.jpg"),
                ImageSweep.unused(files, Set.of("u1_old-used.jpg"), CUTOFF));
    }

    @Test
    void keepsAFileFromTheLastDayEvenIfUnused() {
        assertEquals(List.of(), ImageSweep.unused(
                List.of(file("u1_a.jpg", Duration.ofHours(23))), Set.of(), CUTOFF));
    }

    @Test
    void leavesHiddenFilesAndFilesWithoutATimeAlone() {
        List<ImageSweep.StoredFile> files = List.of(
                file(".gitkeep", Duration.ofDays(30)),
                new ImageSweep.StoredFile("u1_b.jpg", null));
        assertEquals(List.of(), ImageSweep.unused(files, Set.of(), CUTOFF));
    }

    @Test
    void namesThemInOrder() {
        List<ImageSweep.StoredFile> files = List.of(
                file("u2_z.jpg", Duration.ofDays(2)),
                file("u1_a.jpg", Duration.ofDays(2)));
        assertEquals(List.of("u1_a.jpg", "u2_z.jpg"), ImageSweep.unused(files, Set.of(), CUTOFF));
    }
}