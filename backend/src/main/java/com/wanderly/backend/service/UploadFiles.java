package com.wanderly.backend.service;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Uploaded files are not part of a transaction: these delete them only once the database agrees. */
final class UploadFiles {

    private UploadFiles() {
    }

    /** The file behind an "/uploads/..." URL, or null if the URL points anywhere else. */
    static Path resolve(Path uploadRoot, String url) {
        if (url == null || !url.startsWith("/uploads/")) return null;
        Path file = uploadRoot.resolve(url.substring("/uploads/".length())).normalize();
        return file.startsWith(uploadRoot) ? file : null;
    }

    static void deleteAfterCommit(Path file) {
        if (file == null) return;
        afterCompletion(committed -> { if (committed) deleteQuietly(file); });
    }

    static void deleteOnRollback(Path file) {
        if (file == null) return;
        afterCompletion(committed -> { if (!committed) deleteQuietly(file); });
    }

    private static void afterCompletion(java.util.function.Consumer<Boolean> action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.accept(true);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                action.accept(status == STATUS_COMMITTED);
            }
        });
    }

    static void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // A leftover file is harmless.
        }
    }
}
