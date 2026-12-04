package com.tasklink.backend.academic;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SchoolSectionRepository
        extends JpaRepository<SchoolSection, Long> {
    Optional<SchoolSection> findBySchoolYearAndGradeKeyAndNameKey(
            int schoolYear, String gradeKey, String nameKey
    );
}
