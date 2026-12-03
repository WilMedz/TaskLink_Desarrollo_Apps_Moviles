package com.tasklink.backend.academic;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CourseServiceTest {

    @Autowired
    private CourseService service;

    @Test
    void savesCourseWithTrimmedNameAndIncludesItInList() {
        Course saved = service.create("  Matemática  ");

        assertNotNull(saved.getId());
        assertEquals("Matemática", saved.getName());
        assertTrue(service.list().stream()
                .anyMatch(course -> saved.getId().equals(course.getId())));
    }

    @Test
    void rejectsDuplicateIgnoringCaseAndOuterSpaces() {
        service.create("Matemática");

        assertThrows(DataIntegrityViolationException.class,
                () -> service.create("  matemática  "));
    }
}