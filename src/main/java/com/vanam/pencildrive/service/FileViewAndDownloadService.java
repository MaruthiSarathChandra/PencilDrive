package com.vanam.pencildrive.service;
import com.vanam.pencildrive.domain.FilesMetadata;
import com.vanam.pencildrive.domain.User;
import com.vanam.pencildrive.enums.FileStatus;
import com.vanam.pencildrive.repo.FileMetadataRepo;
import com.vanam.pencildrive.security.CurrentUserService;
import jakarta.annotation.Nullable;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
public class FileViewAndDownloadService {
    private final FileMetadataRepo fileMetadataRepo;
    private final FileStorageService fileStorageService;
    private final CurrentUserService currentUserService;
    private final PermissionService permissionService;
    public FileViewAndDownloadService(FileMetadataRepo fileMetadataRepo,
                                      FileStorageService fileStorageService,
                                      CurrentUserService currentUserService,
                                      PermissionService permissionService){

        this.fileMetadataRepo = fileMetadataRepo;
        this.fileStorageService = fileStorageService;
        this.currentUserService = currentUserService;
        this.permissionService = permissionService;
    }



    public ResponseEntity<Resource> getFile(UUID publicFileId,
                                            boolean download,
                                            UUID publicGroupId,
                                            FilesMetadata filesMetadata) {

        String currentUser = currentUserService.getCurrentUserEmail();
        FilesMetadata file;

        if(filesMetadata == null) {
         // 1. Verify file ownership and status
            file = fileMetadataRepo
                    .findByPublicIdAndStatus(
                            publicFileId,
                            FileStatus.READY)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "File not found"));

            boolean isOwner = currentUser.equals(file.getOwner().getEmail());
            boolean canReadFromGroup = false;

            if (publicGroupId != null) {
                canReadFromGroup = permissionService.canRead(publicGroupId, publicFileId, currentUser);
            }
            if (isOwner == false && canReadFromGroup == false) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not authorized"
                );
            }
        } else {
            file = filesMetadata;
        }



        //2. Determine content type
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(
                    file.getContentType()
            );
        } catch (IllegalArgumentException | NullPointerException e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        //3. Determine whether inline viewing is safe
        boolean inlineSupported =
                mediaType.isCompatibleWith(MediaType.IMAGE_PNG)
                        || mediaType.isCompatibleWith(MediaType.IMAGE_JPEG)
                        || mediaType.isCompatibleWith(MediaType.IMAGE_GIF)
                        || mediaType.isCompatibleWith(MediaType.parseMediaType("image/webp"))
                        || mediaType.isCompatibleWith(MediaType.APPLICATION_PDF)
                        || mediaType.isCompatibleWith(MediaType.TEXT_PLAIN);

        // 4. Prepare Content-Disposition
        ContentDisposition disposition = ContentDisposition
                .builder(download || !inlineSupported
                        ? "attachment"
                        : "inline")
                .filename(file.getFileName(), StandardCharsets.UTF_8)
                .build();

        // 5. Retrieve file and return binary response
        try {
            InputStream stream = fileStorageService
                    .retrieveFile(file.getStorageKey());

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            disposition.toString()
                    )
                    .header(
                            "X-Content-Type-Options",
                            "nosniff"
                    )
                    .body(new InputStreamResource(stream));
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "File retrieval failed", e
            );
        }
    }



}
