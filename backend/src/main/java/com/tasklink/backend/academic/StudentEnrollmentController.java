package com.tasklink.backend.academic;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/student-enrollments")
@PreAuthorize("@accountAuthorization.isAdmin(authentication)")
public class StudentEnrollmentController {

    private final StudentEnrollmentService service;

    public StudentEnrollmentController(StudentEnrollmentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentResponse create(@RequestBody CreateEnrollmentRequest request) {
        StudentEnrollment enrollment = service.create(
                request.studentUid(), request.sectionId()
        );

        return new EnrollmentResponse(
                enrollment.getId(),
                enrollment.getStudent().getUid(),
                enrollment.getSection().getId()
        );
    }

    public record CreateEnrollmentRequest(String studentUid, Long sectionId) {}

    public record EnrollmentResponse(Long id, String studentUid, Long sectionId) {}
}