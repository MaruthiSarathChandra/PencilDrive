package com.vanam.pencildrive.repo;

import com.vanam.pencildrive.domain.FileGroupPermissions;
import com.vanam.pencildrive.dto.FileResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface FileGroupPermissionsRepo
        extends JpaRepository<FileGroupPermissions, Long> {

    @Query(value = """
            SELECT new com.vanam.pencildrive.dto.FileResponse(f.owner.email, f)
            FROM FileGroupPermissions fgp
            JOIN fgp.file f
            WHERE fgp.groupId.publicGroupId = :publicGroupId
            AND (fgp.permissionBits > 0 OR f.owner.email = :currentUser)
            """)
    Slice<FileResponse> findFilesByGroupId(
            @Param("publicGroupId") UUID publicGroupId, @Param("currentUser")String currentUser, Pageable pageable);


    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM files f
                
                INNER JOIN file_group_permissions fgp
                    ON fgp.file_id = f.id
                
                INNER JOIN files_groups g
                    ON g.id = fgp.group_id
                
                INNER JOIN group_members gm
                    ON gm.group_id = g.id
                
                INNER JOIN users u
                    ON u.id = gm.user_id
                    
                WHERE f.public_id = :publicGroupId
                AND g.public_group_id = :publicGroupId
                AND u.email = :email
                AND fgp.file_id = :publicFileId
                AND gm.role <> "DELETED"
                AND f.status = "READY"
                AND fgp.permission_bits > 0
            )
            """, nativeQuery = true)
    int canReadd(
            @Param("publicGroupId")UUID publicGroupId,
            @Param("publicFileId") UUID publicFileId,
            @Param("email") String email);

    @Query("""
    SELECT COUNT(fgp) > 0
    FROM FileGroupPermissions fgp
    JOIN fgp.file f
    JOIN fgp.groupId g
    JOIN GroupMembers gm ON gm.groupId = g
    WHERE f.publicId = :publicFileId
      AND g.publicGroupId = :publicGroupId
      AND gm.userId.email = :email
      AND gm.role <> com.vanam.pencildrive.enums.GroupRole.DELETED
      AND f.status = com.vanam.pencildrive.enums.FileStatus.READY
      AND fgp.permissionBits > 0
    """)
    boolean canRead(
            @Param("publicGroupId") UUID publicGroupId,
            @Param("publicFileId") UUID publicFileId,
            @Param("email") String email
    );




    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE FileGroupPermissions fgp
            SET fgp.permissionBits = :permissionBits
            WHERE fgp.groupId IN (
                SELECT g
                FROM Groups g
                WHERE g.publicGroupId = :publicGroupId
            )
            AND fgp.file IN (
                SELECT f
                FROM FilesMetadata f
                WHERE f.publicId = :publicFileId
                AND f.owner.email = :currentUserId
            )
            """)
    int updatePermissionBitsByFileIdAndGroupId(@Param("publicGroupId") UUID publicGroupId,
                                               @Param("publicFileId") UUID publicFileId,
                                               @Param("permissionBits") Integer permissionBits,
                                               @Param("currentUserId")String currentUserId);
}
