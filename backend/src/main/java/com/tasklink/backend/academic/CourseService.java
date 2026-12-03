package com.tasklink.backend.academic;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CourseService {

    private final CourseRepository courses;

    public CourseService(CourseRepository courses) {
        this.courses = courses;
    }

    @Transactional
    public Course create(String name) {
        return courses.saveAndFlush(new Course(name));
    }

    @Transactional(readOnly = true)
    public List<Course> list() {
        return courses.findAll(Sort.by("nameKey"));
    }
}