package com.vanam.pencildrive.repo;

import com.vanam.pencildrive.domain.FilesMetadata;
import com.vanam.pencildrive.domain.FilesPermissions;
import com.vanam.pencildrive.dto.FileResponse;
import com.vanam.pencildrive.enums.PublicLinkStatus;
import com.vanam.pencildrive.service.PublicLinkService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;


@Repository
@Transactional
public interface FilesPermissionsRepo extends JpaRepository<FilesPermissions, Long> {


    @Query("""
            SELECT fp
            FROM FilesPermissions as fp
            WHERE fp.publicLink = :publicLink
            AND fp.publicLinkStatus = :publicLinkStatus
            """)
    Optional<FilesPermissions> findByPublicLinkAndPublicLinkStatus(@Param("publicLink") UUID publicLink, @Param("publicLinkStatus") PublicLinkStatus publicLinkStatus);

    Optional<FilesPermissions> findBypublicLink(UUID publicLink);


    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("""
            UPDATE FilesPermissions fp
            SET fp.publicLinkStatus = :publicLinkStatus
            WHERE fp.fileId.publicId = :publicId
            AND fp.owner.email = :email
            """)
    int updatePublicLinkStatusByPublicLinkAndOwner(@Param("email") String email,
                                           @Param("publicId") UUID publicId,
                                           @Param("publicLinkStatus") PublicLinkStatus publicLinkStatus);
}
