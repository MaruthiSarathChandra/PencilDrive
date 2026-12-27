package com.vanam.pencildrive.domain;


import com.vanam.pencildrive.domain.FilesMetadata;
import com.vanam.pencildrive.domain.User;
import com.vanam.pencildrive.enums.PublicLinkStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "FilesPermissions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "idx_prem_public_link_unique",
                        columnNames = "public_link"
                )
        },
        indexes = {
                @Index(name = "idx_prem_file_public_link_unique", columnList = "file_id, public_link"),
                @Index(name = "idx_perm_file_owner", columnList = "file_id, owner_id")
        }
)
public class FilesPermissions {

    /*
    * ID
    * file_id (FilesMetadata fileId);
    * created_by (UserRepository userId);
    * shared_with_user (UserRepository sharedWithUser);
    * permission_bits (Integer permissionBits);
    * public_link_status (UUID publicLinkStatus);
    * created_at
    * */

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "file_id", nullable = false)
    private FilesMetadata fileId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "public_link", nullable = false)
    private UUID publicLink;

    @Column(name = "permission_bits", nullable = false)
    private Integer permissionBits;

    @Enumerated(EnumType.STRING)
    @Column(name = "public_link_status", nullable = false)
    private PublicLinkStatus publicLinkStatus;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;


    protected FilesPermissions() {}
    public FilesPermissions(
            FilesMetadata fileId,
            User owner,
            UUID publicLink,
            Integer permissionBits
    ) {
        this.fileId = fileId;
        this.owner = owner;
        this.publicLink = publicLink;
        this.permissionBits = permissionBits;
        this.publicLinkStatus = PublicLinkStatus.ACTIVE;
    }

    public static FilesPermissions createRecord(
            FilesMetadata fileId,
            User owner,
            UUID publicLink,
            Integer permissionBits
    ) {
        return new FilesPermissions(
                fileId,
                owner,
                publicLink,
                permissionBits
        );
    }


    //Getter
    public Long getId() { return id; }
    public FilesMetadata getFileId() { return fileId; }
    public User getOwner() { return owner; }
    public UUID getPublicLink() { return publicLink; }
    public Integer getPermissionBits() { return permissionBits; }
    public PublicLinkStatus getPublicLinkStatus() { return publicLinkStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void revoked() {
        this.publicLinkStatus = PublicLinkStatus.REVOKED;
    }
}
