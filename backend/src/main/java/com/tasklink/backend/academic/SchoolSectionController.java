package com.tasklink.backend.academic;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/sections")
@PreAuthorize("@accountAuthorization.isAdmin(authentication)")
public class SchoolSectionController {

    private final SchoolSectionService service;

    public SchoolSectionController(SchoolSectionService service) {
        this.service = service;
    }

    @GetMapping
    public List<SectionResponse> list() {
        return service.list().stream().map(SectionResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SectionResponse create(@RequestBody CreateSectionRequest request) {
        return SectionResponse.from(
                service.create(request.schoolYear(), request.grade(), request.name(), request.period())
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail invalidSection(IllegalArgumentException error) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, error.getMessage()
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail sectionConflict() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "No se pudo registrar la sección. Comprueba si ya existe para ese grado, año y periodo."
        );
    }

    public record CreateSectionRequest(int schoolYear, String grade, String name, String period) {}

    public record SectionResponse(Long id, int schoolYear, String grade, String name, String period) {
        private static SectionResponse from(SchoolSection section) {
            return new SectionResponse(
                    section.getId(),
                    section.getSchoolYear(),
                    section.getGrade(),
                    section.getName(),
                    section.getPeriod()
            );
        }
    }
}
