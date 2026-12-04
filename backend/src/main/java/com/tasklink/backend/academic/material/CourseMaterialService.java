package com.tasklink.backend.academic.material;

import com.tasklink.backend.academic.files.StoredAcademicFile;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.security.AcademicAccess;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CourseMaterialService {

    private final CourseMaterialRepository materials;
    private final AcademicAccess access;

    public CourseMaterialService(CourseMaterialRepository materials, AcademicAccess access) {
        this.materials = materials;
        this.access = access;
    }

    @Transactional
    public Summary publish(Jwt jwt, long assignmentId, String title, StoredAcademicFile file) {
        var assignment = access.ownedAssignment(jwt, assignmentId);
        var material = materials.save(new CourseMaterial(assignment, title, file));
        return new Summary(
                material.getId(), assignmentId, material.getTitle(), file.getFileName(), material.getPublishedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<Summary> listForTeacher(Jwt jwt, long assignmentId) {
        access.ownedAssignment(jwt, assignmentId);
        return summaries(materials.summariesForAssignment(assignmentId));
    }

    @Transactional
    public void delete(Jwt jwt, long assignmentId, long materialId) {
        access.ownedAssignment(jwt, assignmentId);
        materials.delete(materials.findByIdAndAssignment_Id(materialId, assignmentId)
                .orElseThrow(CourseMaterialService::notFound));
    }

    @Transactional(readOnly = true)
    public List<Summary> listForStudent(Jwt jwt) {
        access.requireRole(jwt, AccountRole.ESTUDIANTE);
        return summaries(materials.summariesForEnrolledStudent(jwt.getSubject()));
    }

    @Transactional(readOnly = true)
    public StoredAcademicFile download(Jwt jwt, long materialId) {
        access.requireRole(jwt, AccountRole.ESTUDIANTE);
        return materials.findForEnrolledStudent(materialId, jwt.getSubject()).orElseThrow(CourseMaterialService::notFound)
                .getFile();
    }

    private static List<Summary> summaries(List<CourseMaterialRepository.MaterialSummary> rows) {
        return rows.stream().map(row -> new Summary(
                row.getId(), row.getAssignmentId(), row.getTitle(), row.getFileName(), row.getPublishedAt()
        )).toList();
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "El material no está disponible.");
    }

    public record Summary(long id, long assignmentId, String title, String fileName, Instant publishedAt) {}
}
