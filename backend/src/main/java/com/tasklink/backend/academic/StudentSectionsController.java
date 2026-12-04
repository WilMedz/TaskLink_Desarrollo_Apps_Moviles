package com.tasklink.backend.academic;

import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StudentSectionsController {

    private final StudentEnrollmentService service;

    public StudentSectionsController(StudentEnrollmentService service) {
        this.service = service;
    }

    @GetMapping("/api/student/sections")
    public List<SectionResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.listSectionsForStudent(jwt).stream()
                .map(section -> new SectionResponse(
                        section.getId(),
                        section.getSchoolYear(),
                        section.getGrade(),
                        section.getName(),
                        section.getPeriod()
                ))
                .toList();
    }

    public record SectionResponse(Long id, int schoolYear, String grade, String name, String period) {}
}
