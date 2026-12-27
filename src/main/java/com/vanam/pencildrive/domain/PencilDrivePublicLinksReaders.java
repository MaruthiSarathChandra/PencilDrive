package com.vanam.pencildrive.domain;


import com.vanam.pencildrive.enums.AccountStatus;
import com.vanam.pencildrive.enums.MemberStatus;
import com.vanam.pencildrive.enums.PublicLinkStatus;
import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "pencildrive_public_links_readers",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_files_perm_id_public_link",
                        columnNames = {"files_permissions", "shared_with_user_id"}
                )
        },
        indexes = {
                @Index(name = "idx_reader_file_Perm_shared_with_user_id", columnList = "shared_with_user_id, files_permissions")
        }
)
public class PencilDrivePublicLinksReaders {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "files_permissions", nullable = false)
    private FilesPermissions filesPermissionsId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shared_with_user_id", nullable = true)
    private User sharedWithUserId;

    @Column(name = "ip_address", nullable = false)
    private String ipAddress;

    @Enumerated(EnumType.STRING)
    @Column(name = "member_status", nullable = false)
    private MemberStatus memberStatus;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;


    private PencilDrivePublicLinksReaders() {}

    public PencilDrivePublicLinksReaders(FilesPermissions filesPermissionsId, @Nullable User sharedWithUserId, String ipAddress) {
        this.filesPermissionsId = filesPermissionsId;
        this.sharedWithUserId = sharedWithUserId;
        this.memberStatus = MemberStatus.ACTIVE;
        this.ipAddress = ipAddress;
    }
    public static PencilDrivePublicLinksReaders createReaderRecord(
            FilesPermissions filesPermissions, User sharedWithUser, String ipAddress
    ) {
        return new PencilDrivePublicLinksReaders(filesPermissions, sharedWithUser, ipAddress);
    }

    public void blockmember() { this.memberStatus = MemberStatus.BLOCKED; }
    public void activateMember() { this.memberStatus = MemberStatus.ACTIVE; }
    public void suspendMember(){ this.memberStatus = MemberStatus.SUSPENDED; }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    //Getters
    public Long getId() { return id; }

    public User getSharedWithUserId() { return sharedWithUserId; }

    public MemberStatus getMemberStatus() { return memberStatus; }

    public FilesPermissions getFilesPermissionsId() { return filesPermissionsId; }
}
