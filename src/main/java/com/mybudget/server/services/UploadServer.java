package com.mybudget.server.services;

import com.mybudget.server.exeptions.NotAnImageException;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.*;
import com.mybudget.server.util.images.ImageFiles;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UploadServer {

    private static final List<Class<?>> WITH_IMAGES = List.of(Incomse.class, Expense.class, Transfer.class);
    // every kind of row that can hold an image, for "is this file still used?"
    private static final List<Class<?>> HOLDING_IMAGES = List.of(Incomse.class, Expense.class, Transfer.class, DebtMovement.class);
    private final MongoTemplate mongoTemplate;

    @Value("${upload.dir}")
    private String uploadDir;

    @Value("${imageUploadedUrl}")
    private String imageUploadedUrl;

    public Map<String, String> uploadImage(MultipartFile requestedFile, User user) throws IOException {
        String extension;
        try (InputStream in = requestedFile.getInputStream()) {
            extension = ImageFiles.extensionOf(in.readNBytes(16));
        }
        if (extension == null) throw new NotAnImageException();

        String filename = ImageFiles.nameFor(user.getId(), UUID.randomUUID().toString(), extension);
        Path folder = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = folder.resolve(filename);
        try (InputStream in = requestedFile.getInputStream()) {
            Files.createDirectories(folder);
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            // usually the folder is missing or not writable by the server's user (see the Dockerfile)
            log.error("Could not save an image in {}: {}", folder, e.toString());
            throw e;
        }
        return Map.of("filename", filename, "url", imageUploadedUrl + "/user/images/" + filename);
    }

    // the user's image file; not found for a missing file or someone else's
    public Path imageOf(String filename, User user) {
        Path file = ImageFiles.inside(Paths.get(uploadDir), filename);
        if (file == null || !Files.isRegularFile(file) || !owns(user, filename)) {
            throw new ResourceNotFoundException("Image not found");
        }
        return file;
    }


    // Deletes an image file that no row uses any more: called after a transaction's image was
    // removed or replaced, or the transaction was deleted. A copied row (duplicate) may still
    // point to the same file, so it is kept then. Never fails the change that called it.
    public void forget(String filename) {
        if (filename == null || filename.isBlank()) return;
        try {
            Query used = new Query(Criteria.where("image.filename").is(filename));
            for (Class<?> type : HOLDING_IMAGES) {
                if (mongoTemplate.exists(used, type)) return;
            }
            Path file = ImageFiles.inside(Paths.get(uploadDir), filename);
            if (file != null && Files.deleteIfExists(file)) {
                log.info("Deleted the unused image {}", filename);
            }
        } catch (IOException | RuntimeException e) {
            log.warn("Could not delete the unused image {}: {}", filename, e.toString());
        }
    }

    private boolean owns(User user, String filename) {
        if (ImageFiles.namedFor(filename, user.getId())) return true;
        // an older file: its name says nothing, so look for one of the user's rows that holds it
        Query query = new Query(Criteria.where("user").is(user).and("image.filename").is(filename));
        for (Class<?> type : WITH_IMAGES) {
            if (mongoTemplate.exists(query, type)) return true;
        }
        return false;
    }
}