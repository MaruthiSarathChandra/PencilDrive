package com.vanam.pencildrive.service;
import com.vanam.pencildrive.dto.FileResponse;
import com.vanam.pencildrive.security.CurrentUserService;
import org.springframework.data.domain.Slice;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;


@Service
public class GroupFilesService {
    private final CurrentUserService currentUserService;
    private final PermissionService permissionService;
    public GroupFilesService(CurrentUserService currentUserService,
                             PermissionService permissionService) {
        this.currentUserService = currentUserService;
        this.permissionService = permissionService;
    }


    public Slice<FileResponse> getGroupsFiles(UUID publicGroupId, int page) {
        String currentUser = currentUserService.getCurrentUserEmail();
        System.out.println(currentUser);
        if(currentUser.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to perform this request"
            );
        }
        publicGroupId = UUID.fromString(publicGroupId.toString().trim());

        if(publicGroupId.equals(null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Try Again, After Reloading the Website"
            );
        }
        return permissionService.getGroupFiles(publicGroupId, currentUser, page);
    }



    public boolean updateFilePermissions(UUID publicGroupId,
                                      UUID publicFileId,Integer permissionBits) {

        String currentUser = currentUserService.getCurrentUserEmail();

        //1. verification
        if(currentUser.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to perform this request"
            );
        }

        return permissionService.updateFilePermissions(publicGroupId, publicFileId, permissionBits, currentUser);
    }
}
