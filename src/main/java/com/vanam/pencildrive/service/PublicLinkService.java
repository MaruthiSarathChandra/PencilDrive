package com.vanam.pencildrive.service;
import com.vanam.pencildrive.domain.FilesMetadata;
import com.vanam.pencildrive.domain.FilesPermissions;
import com.vanam.pencildrive.domain.PencilDrivePublicLinksReaders;
import com.vanam.pencildrive.domain.User;
import com.vanam.pencildrive.dto.FileResponse;
import com.vanam.pencildrive.enums.FileStatus;
import com.vanam.pencildrive.repo.FileMetadataRepo;
import com.vanam.pencildrive.repo.PencilDrivePublicLinksReadersRepo;
import com.vanam.pencildrive.security.CurrentUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;


@Service
public class PublicLinkService {


    /*
    *  Read, write
    * */

    private final CurrentUserService currentUserService;
    private final FileMetadataRepo fileMetadataRepo;
    private final EncryptDecryptPublicLink encryptDecryptPublicLink;
    private final PermissionService permissionService;
    private static final Logger log = LoggerFactory.getLogger(GroupMemberService.class);
    private final FileViewAndDownloadService fileViewAndDownloadService;
    private final PencilDrivePublicLinksReadersRepo pencilDrivePublicLinksReadersRepo;

    public PublicLinkService(CurrentUserService currentUserService,
                             FileMetadataRepo fileMetadataRepo,
                             EncryptDecryptPublicLink encryptDecryptPublicLink,
                             PermissionService permissionService,
                             FileViewAndDownloadService fileViewAndDownloadService,
                             PencilDrivePublicLinksReadersRepo pencilDrivePublicLinksReadersRepo) {
        this.currentUserService = currentUserService;
        this.fileMetadataRepo = fileMetadataRepo;
        this.encryptDecryptPublicLink = encryptDecryptPublicLink;
        this.permissionService = permissionService;
        this.fileViewAndDownloadService = fileViewAndDownloadService;
        this.pencilDrivePublicLinksReadersRepo = pencilDrivePublicLinksReadersRepo;
    }

    public String generatePublicLink(UUID publicFileId) {

        User user = currentUserService.requireCurrentUserObject()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Found Token Missing, Try Again"));

        FilesMetadata file =
                fileMetadataRepo.findByPublicIdAndOwnerIdAndStatus(
                        publicFileId,
                        user.getId(),
                        FileStatus.READY
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Something went wrong.."));

        UUID publicShareId = UUID.randomUUID();
        String link = encryptDecryptPublicLink.encryptUuid(publicShareId);

        permissionService.createPublicLinkRecord(file, user, publicShareId,15);
        return link;
    }


    /*
    * GetMapping -> to PublicLinkService -> PermissionService
    * */
    public ResponseEntity<Resource> getFileByPublicLink(String link) {

        if(link.isEmpty() || link == null) {
            log.error("Request Found with Empty link.....", currentUserService.extractClientIp());
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Link not found 😁"
            );
        }

        UUID publicId = encryptDecryptPublicLink.decryptUuid(link);
        if(publicId == null) {
            throw new RuntimeException("");
        }

        // <---------------------------| 1.0  Gathering IP Address Of Machine |--------------------------->|
        String ipAddress = currentUserService.extractClientIp();
        String email = currentUserService.getCurrentUserEmail();


        User user = null;
        if(email != null && !email.isBlank()) {
            user = currentUserService.requireCurrentUserObject()
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Try again...."));
        }

        if(ipAddress.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Authorization Required");
        }


        // <---------------------------| 2.0 Fetch Actual File UUID from FilesPermissions |--------------------------->|
        FilesPermissions filesPermissions =
                permissionService.getFileByLink(publicId);


        // <---------------------------| 3.0 Create Reader Record & Fetch Actual File |--------------------------->|
        try {
            PencilDrivePublicLinksReaders record = PencilDrivePublicLinksReaders
                    .createReaderRecord(
                            filesPermissions,
                            user,
                            ipAddress);
            pencilDrivePublicLinksReadersRepo.save(record);

            return fileViewAndDownloadService
                .getFile(
                        filesPermissions.getFileId().getPublicId(),
                        true,
                        null, filesPermissions.getFileId());

        } catch (Exception e) {
            throw new RuntimeException(e.toString() +
                    "We are phasing downtime😁. Try again after few minutes");
        }
    }


    /*
    * GetMapping
    *   -> from DriverAPIController
    *       -> PublicLinkService
    *           -> to PermissionService
    * */
    public Slice<FileResponse> getSharedWithMe(int page, int pageSize) {

        // <---------------------------| 1.0 Validation Parameters |---------------------------> |
        if(page < 0 || pageSize < 0) { page = 0; pageSize = 10; }

        // <---------------------------| 2.0 User Extraction & Validation |--------------------------->
        String user = currentUserService.getCurrentUserEmail();

        if(user.isEmpty() || user.equals(null)) {
            throw new RuntimeException("Some thing went wrong, Try Again 🥴......");
        }

        return permissionService.getSharedWithMe(user, page, pageSize);
    }



    /*
    * Shared File From Drive
    * -> from DriverAPIController
    *    -> to publicLinkService
    * */
    public ResponseEntity<Resource> getSharedFile(UUID publicId) {
        FilesPermissions filesPermissions = permissionService.getFilePublicId(publicId);

        return fileViewAndDownloadService
                .getFile(
                        filesPermissions.getFileId().getPublicId(),
                        false, null, filesPermissions.getFileId());
    }


    /*
    * PatchMapping
    * */
    public int revokePublicLink(UUID publicId) {
        String email = currentUserService.getCurrentUserEmail();
        return permissionService.updatePublicLinkStatus(email, publicId);
    }
}
