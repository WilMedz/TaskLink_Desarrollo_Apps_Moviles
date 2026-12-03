package com.tasklink.backend.academic;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SchoolSectionRepository
        extends JpaRepository<SchoolSection, Long> {
}