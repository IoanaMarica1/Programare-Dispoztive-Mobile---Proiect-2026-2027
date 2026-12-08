package com.wanderly.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

/** Stores the one optional photo of a review, checked and compressed the same way as avatars. */
@Service
public class ReviewPhotoService {

    public static final String PHOTO_URL_PREFIX = "/uploads/reviews/";
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png");
    private static final int MAX_DIMENSION = 1024;

    private final Path uploadRoot;
    private final Path photoDir;

    public ReviewPhotoService(@Value("${app.upload-dir}") String uploadDir) {
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
        this.photoDir = uploadRoot.resolve("reviews");
    }

    /** Saves the photo and returns its URL. The file is removed again if the transaction rolls back. */
    public String store(UUID reviewId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please choose an image.");
        }
        if (!ALLOWED_TYPES.contains(file.getContentType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only JPEG and PNG images are allowed.");
        }
        String fileName = "review-" + reviewId + "-" + UUID.randomUUID() + ".jpg";
        Path target = photoDir.resolve(fileName);
        AvatarService.writeCompressedJpeg(AvatarService.resize(AvatarService.read(file), MAX_DIMENSION), target);
        UploadFiles.deleteOnRollback(target);
        return PHOTO_URL_PREFIX + fileName;
    }

    public void deleteAfterCommit(String url) {
        UploadFiles.deleteAfterCommit(UploadFiles.resolve(uploadRoot, url));
    }
}
