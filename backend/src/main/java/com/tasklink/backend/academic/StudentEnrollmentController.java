package com.tasklink.backend.academic;

import com.tasklink.backend.api.ApiPage;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    private final StudentEnrollmentRepository enrollments;

    public StudentEnrollmentController(StudentEnrollmentService service, StudentEnrollmentRepository enrollments) {
        this.service = service;
        this.enrollments = enrollments;
    }

    @GetMapping
    public ApiPage<EnrollmentResponse> list(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return ApiPage.from(enrollments.findAllByOrderByIdDesc(ApiPage.request(page, size)).map(this::toResponse));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentResponse create(@RequestBody CreateEnrollmentRequest request) {
        StudentEnrollment enrollment = service.create(
                request.studentUid(), request.sectionId()
        );

        return toResponse(enrollment);
    }

    private EnrollmentResponse toResponse(StudentEnrollment enrollment) {
        return new EnrollmentResponse(
                enrollment.getId(),
                enrollment.getStudent().getUid(),
                enrollment.getSection().getId()
        );
    }

    public record CreateEnrollmentRequest(String studentUid, Long sectionId) {}

    public record EnrollmentResponse(Long id, String studentUid, Long sectionId) {}
}