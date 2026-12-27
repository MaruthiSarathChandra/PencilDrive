package com.vanam.pencildrive.service;


import com.vanam.pencildrive.domain.*;
import com.vanam.pencildrive.dto.FileResponse;
import com.vanam.pencildrive.enums.FileStatus;
import com.vanam.pencildrive.enums.MemberStatus;
import com.vanam.pencildrive.enums.PublicLinkStatus;
import com.vanam.pencildrive.repo.FileGroupPermissionsRepo;
import com.vanam.pencildrive.repo.FileMetadataRepo;
import com.vanam.pencildrive.repo.FilesPermissionsRepo;
import com.vanam.pencildrive.repo.PencilDrivePublicLinksReadersRepo;
import org.apache.kafka.common.errors.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.data.web.SpringDataWebProperties;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLOutput;
import java.util.Optional;
import java.util.UUID;


/**
     * Permission service.
     *
     * Handles all file permission and access-control logic.
     * This service checks whether a user can read, write, delete, share,
     * or manage a file.
     *
     * It supports:
     * 1. Owner-based access.
     * 2. Direct user-to-user file sharing.
     * 3. Group-based file sharing.
     *
     * Controllers and file services should call this service before returning,
     * modifying, deleting, or sharing protected file data.
     */

@Service
public class PermissionService {


    private static final Logger log = LoggerFactory.getLogger(PermissionService.class);
    private final FileMetadataRepo fileMetadataRepo;
    private final FileGroupPermissionsRepo fileGroupPermissionsRepo;
    private final FilesPermissionsRepo filesPermissionsRepo;
    private final PencilDrivePublicLinksReadersRepo pencilDrivePublicLinksReadersRepo;
    public PermissionService(
            FileMetadataRepo fileMetadataRepo,
            FileGroupPermissionsRepo fileGroupPermissionsRepo,
            FilesPermissionsRepo filesPermissionsRepo,
            PencilDrivePublicLinksReadersRepo pencilDrivePublicLinksReadersRepo
    ) {
        this.fileMetadataRepo = fileMetadataRepo;
        this.fileGroupPermissionsRepo = fileGroupPermissionsRepo;
        this.filesPermissionsRepo = filesPermissionsRepo;
        this.pencilDrivePublicLinksReadersRepo = pencilDrivePublicLinksReadersRepo;
    }



    //<------------------------------------| Adding Existing File into the Group |------------------------------------>
    public boolean shareFileWithGroup(Groups groupId, UUID file, User owner, Integer permissionBits) {

        /** 1. Check Whether File is Empty. */
        if(file == null) {
            return false;
        }


        /** 2. Check Whether File Matches User And Data*/

        Optional<FilesMetadata> verifiedFile = null;
        try {
            verifiedFile =
                    fileMetadataRepo.findByPublicIdAndOwnerIdAndStatus(file, owner.getId(), FileStatus.READY);

            if(verifiedFile.isEmpty()) { return false; }

        } catch(RuntimeException e) {
            if(e instanceof org.springframework.dao.DataAccessException ) {
                log.error("Confirmed: This is a database error ! -> Class : PermissionService.addFile.Line -> no.65" + e.toString());
            } else {
                log.warn(
                        owner + " " +file + " " +groupId.getId() + " Doesn't match, Cause Malicious attempt" +
                        "Malicous Activity detected" + e.toString() + "" + owner + "" +
                        "User Doesn't Have Any permission to perform this task {PermissionService/addFile}");
            }
            return false;
        }

        /** 3. Create Instance Of FileGroupPermissions Class*/ 
        FileGroupPermissions pendingFileGroupPermission =
                FileGroupPermissions.Create(
                        verifiedFile.get(),
                        groupId,
                        permissionBits,
                        owner
                );

        /** 4. Save And Flush Object*/
        try {
            fileGroupPermissionsRepo.saveAndFlush(pendingFileGroupPermission);
        } catch (DataIntegrityViolationException e) {
            log.info("Idempotent resolution: File {} is already shared with Group {}", file, groupId.getId());
            return true;
        } catch (DataAccessException e) {
            log.error("Confirmed: This is a database error ! -> Class : PermissionService.addFile.Line -> no.65");
            return false;
        } catch (RuntimeException e) {
            log.warn(
                    owner + " " +file + " " +groupId.getId() + " Doesn't match, Cause Malicious attempt"
                            + "Malicous Activity detected");
            return false;
        }
        return true;

    }


    public Slice<FileResponse> getGroupFiles(UUID publicGroupId, String currentUser, int page) {

        //<--------------------> |Defining Page Outline to inject in Sql Query| <------------------------>
        Pageable pageable = PageRequest.of(
                page,
                50,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc( "id")
                )
        );

        return fileGroupPermissionsRepo.findFilesByGroupId(publicGroupId, currentUser, pageable);
    }

    public boolean canRead(UUID publicGroupId, UUID publicFileId, String email) {
        if(fileGroupPermissionsRepo.canRead(publicGroupId, publicFileId, email)) {
            return true;
        };
        return false;
    }

    @Transactional
    public boolean updateFilePermissions(UUID publicGroupId,
                                         UUID publicFileId,
                                         Integer permissionBits,String currentUserId) {

        int response = fileGroupPermissionsRepo
                .updatePermissionBitsByFileIdAndGroupId(
                        publicGroupId,
                        publicFileId,
                        permissionBits,
                        currentUserId);
        if(response == 1) {
            return true;
        }
        return false;
    }



    /*
    * PostMapping -> from publicLinkService -> to permissionService
    * */
    public FilesPermissions createPublicLinkRecord(FilesMetadata file, User user, UUID link, Integer permissionBits) {
        try {
            FilesPermissions record = FilesPermissions.createRecord(file, user, link, permissionBits);
            return filesPermissionsRepo.saveAndFlush(record);
        } catch (Exception e ){
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, e.toString() + "Some thing Went wrong, Try agian....");
        }
    }


    /*
    * GetMapping
    *   -> from publicLinkService
    *       -> to permissionService
    * */
    public FilesPermissions getFileByLink(UUID publicId) {
        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        return filesPermissionsRepo.findByPublicLinkAndPublicLinkStatus(publicId, PublicLinkStatus.ACTIVE)
                .orElseThrow(()-> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Something went wrong, Try again......"));
    }



    public Slice<FileResponse> getSharedWithMe(String user, int page, int pageSize) {
        // <---------------------------| 1.0  Pagination |--------------------------->|
        Pageable pageable = PageRequest.of(
                page,
                pageSize,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        return pencilDrivePublicLinksReadersRepo.findBySharedWithUserAndMemberStatus(user, MemberStatus.ACTIVE, pageable);
    }

    /*
    * @PatchMapping
    *   -> From PublicLinkService
    *       -> to PermissionService
    * */
    public int updatePublicLinkStatus(String email, UUID publicId) {
        return filesPermissionsRepo.updatePublicLinkStatusByPublicLinkAndOwner(email, publicId, PublicLinkStatus.REVOKED);
    }

    public FilesPermissions getFilePublicId(UUID publicLinkId) {
        return filesPermissionsRepo.findBypublicLink(publicLinkId)
                .orElseThrow(() ->  new ResourceNotFoundException("Public link not found"));
    }

}
