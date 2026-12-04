package com.tasklink.backend.academic.material;

import com.tasklink.backend.academic.TeachingAssignment;
import com.tasklink.backend.academic.files.StoredAcademicFile;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "course_materials", indexes = @Index(
        name = "idx_materials_assignment", columnList = "teaching_assignment_id"
))
public class CourseMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teaching_assignment_id", nullable = false)
    private TeachingAssignment assignment;

    @Column(nullable = false, length = 120)
    private String title;

    @Embedded
    private StoredAcademicFile file;

    @Column(name = "published_at", nullable = false, updatable = false)
    private Instant publishedAt;

    protected CourseMaterial() {}

    public CourseMaterial(TeachingAssignment assignment, String title, StoredAcademicFile file) {
        String normalized = title == null ? "" : title.strip();
        if (normalized.isEmpty() || normalized.length() > 120) {
            throw new IllegalArgumentException("El material requiere un título de entre 1 y 120 caracteres.");
        }
        this.assignment = Objects.requireNonNull(assignment);
        this.title = normalized;
        this.file = Objects.requireNonNull(file);
        this.publishedAt = Instant.now();
    }

    public Long getId() { return id; }
    public TeachingAssignment getAssignment() { return assignment; }
    public String getTitle() { return title; }
    public StoredAcademicFile getFile() { return file; }
    public Instant getPublishedAt() { return publishedAt; }
}
