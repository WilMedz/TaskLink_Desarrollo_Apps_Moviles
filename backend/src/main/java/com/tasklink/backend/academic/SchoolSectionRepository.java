package com.tasklink.backend.academic;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SchoolSectionRepository
        extends JpaRepository<SchoolSection, Long> {
    Optional<SchoolSection> findBySchoolYearAndPeriodAndGradeKeyAndNameKey(
            int schoolYear, String period, String gradeKey, String nameKey
    );
}
