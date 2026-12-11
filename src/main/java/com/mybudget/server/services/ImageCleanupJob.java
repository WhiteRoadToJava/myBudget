package com.mybudget.server.services;

import com.mybudget.server.modules.DebtMovement;
import com.mybudget.server.modules.Expense;
import com.mybudget.server.modules.Incomse;
import com.mybudget.server.modules.Transfer;
import com.mybudget.server.util.images.ImageFiles;
import com.mybudget.server.util.images.ImageSweep;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

// Once a day: deletes the image files no transaction points to, such as a photo uploaded in a
// form that was then cancelled, or replaced by another photo before saving. Files younger than a
// day are kept (their form may still be open). Changing or deleting a transaction already
// removes its old photo at once (UploadServer.forget); this catches what is left over.
@Slf4j
@Component
@RequiredArgsConstructor
public class ImageCleanupJob {

    private static final List<Class<?>> HOLDING_IMAGES = List.of(Incomse.class, Expense.class, Transfer.class, DebtMovement.class);
    private static final Duration KEEP_NEW = Duration.ofDays(1);

    private final MongoTemplate mongoTemplate;

    @Value("${upload.dir}")
    private String uploadDir;

    // 03:30 in the app's zone, when nobody is likely to be filling in a form
    @Scheduled(cron = "${app.images.cleanup-cron:0 30 3 * * *}", zone = "${app.subscription.zone:Asia/Damascus}")
    public void run() {
        Path folder = Paths.get(uploadDir).toAbsolutePath().normalize();
        if (!Files.isDirectory(folder)) return;
        try {
            List<ImageSweep.StoredFile> files = filesIn(folder);
            List<String> unused = ImageSweep.unused(files, usedNames(), Instant.now().minus(KEEP_NEW));
            int deleted = 0;
            for (String name : unused) {
                Path file = ImageFiles.inside(folder, name);
                if (file == null) continue;
                try {
                    if (Files.deleteIfExists(file)) deleted++;
                } catch (IOException e) {
                    log.warn("Could not delete the unused image {}: {}", name, e.toString());
                }
            }
            if (deleted > 0) log.info("Image cleanup: deleted {} unused images of {}", deleted, files.size());
        } catch (IOException | RuntimeException e) {
            // never stop the app for this; it runs again tomorrow
            log.warn("Image cleanup failed: {}", e.toString());
        }
    }

    // the file names some row points to, all users together
    private Set<String> usedNames() {
        Set<String> used = new HashSet<>();
        Query withImage = new Query(Criteria.where("image.filename").exists(true));
        for (Class<?> type : HOLDING_IMAGES) {
            used.addAll(mongoTemplate.findDistinct(withImage, "image.filename", type, String.class));
        }
        return used;
    }

    private static List<ImageSweep.StoredFile> filesIn(Path folder) throws IOException {
        List<ImageSweep.StoredFile> files = new ArrayList<>();
        try (Stream<Path> list = Files.list(folder)) {
            for (Path path : (Iterable<Path>) list::iterator) {
                if (!Files.isRegularFile(path)) continue;
                files.add(new ImageSweep.StoredFile(path.getFileName().toString(),
                        Files.getLastModifiedTime(path).toInstant()));
            }
        }
        return files;
    }
}