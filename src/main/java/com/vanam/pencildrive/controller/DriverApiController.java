package com.vanam.pencildrive.controller;
import com.vanam.pencildrive.dto.*;
import com.vanam.pencildrive.service.*;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Slice;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/drive/data")
public class DriverApiController {

    /**
     * 0. Profile {
     * 0.1 update Profile
     * 0.2 Delete Profile
     * 0.3 Orginization/User
     * 0.4 PencilDrive Application Owner Administor
     * }
     * 1. Projects
     * 2. MyDrive                                           //check
     * 3. Shared with Me
     * 4. Starred
     * 5. Trash Bin {Not Delete File}
     * 6. Storage Used / Space Availalbe                    //check
     * 7. Upload                                            //check
     * 8. Get File (View) / Create File (txt, powerpoint, excel, word) / Download
     * 9. Delete
     * 10. Permission / Update Permission
     * 11. AI Agent
     * 12. Get More Storage {Related to Payments and Purchases}
     *
     **/
    private final DriveFileService driveFileService;
    private final GroupService groupService;
    private final GroupMemberService groupMemberService;
    private final FileViewAndDownloadService fileDownloadService;
    private final GroupFilesService groupFilesService;
    private final PublicLinkService publicLinkService;

    public DriverApiController(DriveFileService driveFileService,
                               GroupService groupService,
                               GroupMemberService groupMemberService,
                               FileViewAndDownloadService fileDownloadService,
                               GroupFilesService groupFilesService,
                               PublicLinkService publicLinkService) {

        this.driveFileService = driveFileService;
        this.groupService = groupService;
        this.groupMemberService = groupMemberService;
        this.fileDownloadService = fileDownloadService;
        this.groupFilesService = groupFilesService;
        this.publicLinkService = publicLinkService;
    }


    @GetMapping("/projects")
    public ResponseEntity<List<String>> getProjects() {

        //Fake Code, Develop Code
        List<String> array = new ArrayList<>();
        return ResponseEntity.ok(array);
    }

    @PostMapping("/create-group")
    public ResponseEntity<CreateGroupResponse> createGroup(@RequestBody CreateGroupRequest createGroupRequest) {
        return ResponseEntity.ok(groupService.createGroup(createGroupRequest));
    }

    @GetMapping("/files/my-drive")
    public ResponseEntity<Slice<FileResponse>> getMyDrive(@RequestParam(defaultValue = "0") int page) {
        return ResponseEntity.ok(driveFileService.getMyDriveFiles(page));
    }
    @GetMapping("/files/share/{publicId}")
    public ResponseEntity<String> getPublicLink(@PathVariable UUID publicId){
        return ResponseEntity.ok(publicLinkService.generatePublicLink(publicId));
    }

    @GetMapping("/files/sharedwithme")
    public ResponseEntity<Slice<FileResponse>> getSharedWithMe(@RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(publicLinkService.getSharedWithMe(page, pageSize));

    }
    @GetMapping("/file/shared-link/{link}")
    public ResponseEntity<Resource> getSharedLink(@PathVariable String link) {
        return ResponseEntity.ok(publicLinkService.getFileByPublicLink(link).getBody());
    }

    @GetMapping("/shared/files/{publicId}")
    public ResponseEntity<Resource> getSharedFile(@PathVariable UUID publicId) {
        return publicLinkService.getSharedFile(publicId);
    }

    @PatchMapping("/shared/files/revoke/{publicId}")
    public ResponseEntity<Void> revokePublicId(@PathVariable UUID publicId) {
        System.out.println(publicLinkService.revokePublicLink(publicId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/files/starred")
    public ResponseEntity<List<String>> getStarred() {
        //Fake Code, Develop Code
        List<String> array = new ArrayList<>();
        return ResponseEntity.ok(array);
    }

    @PutMapping("/files/{id}/star")
    public ResponseEntity<MessageResponse> starFile(@PathVariable Long id) { //update need Id return type regarding to System Architecture / Database(entity) Architecture
        //Fake Code, Develop Code
        return ResponseEntity.ok( new MessageResponse("File starred successfully"));
    }

    @GetMapping("/trash")
    public ResponseEntity<List<String>> getTrash() {
        //Fake Code, Develop Code
        List<String> array = new ArrayList<>();
        return ResponseEntity.ok(array);
    }

    @GetMapping("/files/storage")
    public ResponseEntity<MessageResponse> getStorage() {

        //Fake Code, Develop Code
        return ResponseEntity.ok( new MessageResponse("File starred successfully"));
    }

    @PostMapping("/files/upload")
    public ResponseEntity<UploadFileResponse> upload(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(driveFileService.uploadFile(file, null, null));
    }


    @GetMapping("/files/{publicFileId}")
    public ResponseEntity<Resource> getFile(@PathVariable UUID publicFileId,
                                            @RequestParam(value = "publicGroupId", required = false) UUID publicGroupId,
                                            @RequestParam(defaultValue = "false") boolean download) {
        return fileDownloadService.getFile(publicFileId, download, publicGroupId, null);
    }

    @GetMapping("/{publicGroupId}/group-members")
    public ResponseEntity<GetGroupMembersResponse> getGroupMembersByGroup(@PathVariable UUID publicGroupId,
                                                                          @RequestParam(defaultValue = "0") int page,
                                                                          @RequestParam(defaultValue = "25") int pageSize) {
        return ResponseEntity.ok(groupMemberService.getGroupMembers(publicGroupId, page, pageSize));
    }

    @PostMapping("/add-member")
    public ResponseEntity<GetGroupMembersResponse> addMemeberByGroup(@RequestBody AddMemberToExistingGroup members) {
        return ResponseEntity.ok(groupMemberService.addMemeberByGroup(members));
    }

    @DeleteMapping("/remove-group-member")
    public ResponseEntity<Void> deleteGroupMembers(
            @RequestBody DeleteGroupMembers deleteGroupMembers
    ){

        groupMemberService.removeMemeber(deleteGroupMembers);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/groups")
    public ResponseEntity<List<GetGroups>> getGroups(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int pageSize
    ) {
        return ResponseEntity.ok(groupService.getGroups(page, pageSize));
    }


    @GetMapping("/groups/{publicGroupId}/files")
    public ResponseEntity<Slice<FileResponse>> getGroupFiles(
            @PathVariable UUID publicGroupId,
            @RequestParam(defaultValue = "0") int page) {
        return ResponseEntity.ok(groupFilesService.getGroupsFiles(publicGroupId,page));
    }

    @PutMapping("/groups/{publicGroupId}/files/{publicFileId}/permissions")
    public ResponseEntity<Void> updateFilePermissons(@PathVariable(required = true) UUID publicGroupId,
                                               @PathVariable(required = true) UUID publicFileId,
                                               @RequestBody UpdatePermissionRequest permissionBits) {

        groupFilesService.updateFilePermissions(publicGroupId, publicFileId, permissionBits.bits());
        return ResponseEntity.noContent().build();
    }

    @PostMapping(
            value = "/groups/{publicGroupId}/files/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadFileResponse> uploadToGroup(@PathVariable UUID publicGroupId,
                                                            @RequestParam("file") MultipartFile file,
                                                            @RequestParam("permissionBits") Integer permissionBits) {
        return ResponseEntity.ok(driveFileService.uploadFile(file, publicGroupId, permissionBits));
    }
}

