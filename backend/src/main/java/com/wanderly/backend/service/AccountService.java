package com.wanderly.backend.service;

import com.wanderly.backend.model.User;
import com.wanderly.backend.repository.ReviewRepository;
import com.wanderly.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.util.List;

/**
 * Deletes a traveler's account and everything that is theirs (privacy requirement, F2). The database
 * cascades take preferences, visits, trips, reviews, reports and ranking events; group trips organised by
 * others keep the member's row without the account. Uploaded files go once the delete is committed.
 */
@Service
public class AccountService {

    private final UserService userService;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final Path uploadRoot;

    public AccountService(UserService userService, UserRepository userRepository, ReviewRepository reviewRepository,
                          @Value("${app.upload-dir}") String uploadDir) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public void deleteAccount(String email) {
        User user = userService.getByEmail(email);
        List<String> files = new java.util.ArrayList<>(reviewRepository.findPhotosByUserEmail(email));
        files.add(user.getProfilePicture());
        userRepository.delete(user);
        userRepository.flush();
        files.forEach(url -> UploadFiles.deleteAfterCommit(UploadFiles.resolve(uploadRoot, url)));
    }
}
