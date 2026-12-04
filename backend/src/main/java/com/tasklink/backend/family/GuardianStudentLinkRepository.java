package com.tasklink.backend.family;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GuardianStudentLinkRepository extends JpaRepository<GuardianStudentLink, Long> {

    @EntityGraph(attributePaths = {"guardian", "student"})
    Page<GuardianStudentLink> findAllByOrderByIdAsc(Pageable page);

    @EntityGraph(attributePaths = "student")
    List<GuardianStudentLink> findByGuardian_UidOrderByIdAsc(String guardianUid);

    @EntityGraph(attributePaths = "guardian")
    List<GuardianStudentLink> findByStudent_UidOrderByIdAsc(String studentUid);

    Optional<GuardianStudentLink> findByGuardian_UidAndStudent_Uid(String guardianUid, String studentUid);

    boolean existsByGuardian_UidAndStudent_Uid(String guardianUid, String studentUid);
}
