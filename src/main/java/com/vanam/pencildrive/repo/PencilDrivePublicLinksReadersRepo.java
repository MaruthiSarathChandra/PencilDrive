package com.vanam.pencildrive.repo;
import com.vanam.pencildrive.domain.PencilDrivePublicLinksReaders;
import com.vanam.pencildrive.domain.User;
import com.vanam.pencildrive.dto.FileResponse;
import com.vanam.pencildrive.enums.MemberStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;


@Repository
public interface PencilDrivePublicLinksReadersRepo extends JpaRepository<PencilDrivePublicLinksReaders, Long> {

    @Query("""
            SELECT new com.vanam.pencildrive.dto.FileResponse(fp.owner.email, fp.fileId, fp.publicLink)
            FROM PencilDrivePublicLinksReaders pdpl
            INNER JOIN pdpl.sharedWithUserId u
            INNER JOIN pdpl.filesPermissionsId fp
            WHERE u.email = :email
            AND pdpl.memberStatus = :memberStatus
            """)
    Slice<FileResponse> findBySharedWithUserAndMemberStatus(@Param("email")String email,
                                                            @Param("memberStatus")MemberStatus memberStatus,
                                                            @Param("pageable")Pageable pageable);
}
