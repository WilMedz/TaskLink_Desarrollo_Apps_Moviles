package com.tasklink.backend.academic;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository
        extends JpaRepository<Course, Long> {
    Optional<Course> findByNameKey(String nameKey);
}
