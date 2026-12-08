package com.mybudget.server.controllers;

import com.mybudget.server.services.UploadServer;
import com.mybudget.server.util.UserUtils;
import com.mybudget.server.util.images.ImageFiles;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/user")
public class UploadController {

    private final UploadServer uploadServer;
    private final UserUtils userUtils;

    @PostMapping("/upload/upload-image")
    public ResponseEntity<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(uploadServer.uploadImage(file, userUtils.getCurrentAuthenticatedUser()));
    }

    // only the owner gets the image; "private" so Cloudflare does not keep a copy for others
    @GetMapping("/images/{filename}")
    public ResponseEntity<Resource> image(@PathVariable String filename) {
        Path file = uploadServer.imageOf(filename, userUtils.getCurrentAuthenticatedUser());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(ImageFiles.contentType(filename)))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(file));
    }
}