package com.tasklink.backend.academic.material;

import com.tasklink.backend.academic.files.AcademicFileHttp;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class CourseMaterialController {

    private static final String ASSIGNMENT_MATERIALS = "/api/teacher/teaching-assignments/{assignmentId}/materials";
    private final CourseMaterialService materials;

    public CourseMaterialController(CourseMaterialService materials) {
        this.materials = materials;
    }

    @PostMapping(value = ASSIGNMENT_MATERIALS, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CourseMaterialService.Summary publish(
            @AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId,
            @RequestParam @NotBlank @Size(max = 120) String title, @RequestParam MultipartFile file
    ) {
        return materials.publish(jwt, assignmentId, title, AcademicFileHttp.read(file));
    }

    @GetMapping(ASSIGNMENT_MATERIALS)
    public List<CourseMaterialService.Summary> listForTeacher(@AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId) {
        return materials.listForTeacher(jwt, assignmentId);
    }

    @DeleteMapping(ASSIGNMENT_MATERIALS + "/{materialId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long assignmentId, @PathVariable long materialId) {
        materials.delete(jwt, assignmentId, materialId);
    }

    @GetMapping("/api/student/materials")
    public List<CourseMaterialService.Summary> listForStudent(@AuthenticationPrincipal Jwt jwt) {
        return materials.listForStudent(jwt);
    }

    @GetMapping("/api/student/materials/{materialId}/download")
    public ResponseEntity<byte[]> download(@AuthenticationPrincipal Jwt jwt, @PathVariable long materialId) {
        return AcademicFileHttp.download(materials.download(jwt, materialId));
    }
}
