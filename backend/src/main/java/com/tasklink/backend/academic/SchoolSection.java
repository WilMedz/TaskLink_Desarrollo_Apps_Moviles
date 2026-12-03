package com.tasklink.backend.academic;

import jakarta.persistence.*;
import java.util.Locale;

@Entity
@Table(
        name = "school_sections",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_school_section_year_grade_name",
                columnNames = {"school_year", "grade_key", "name_key"}
        )
)
public class SchoolSection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "school_year", nullable = false)
    private int schoolYear;

    @Column(nullable = false, length = 60)
    private String grade;

    @Column(nullable = false, length = 30)
    private String name;

    @Column(name = "grade_key", nullable = false, length = 180)
    private String gradeKey;

    @Column(name = "name_key", nullable = false, length = 90)
    private String nameKey;

    protected SchoolSection() {
    }

    public SchoolSection(int schoolYear, String grade, String name) {
        if (schoolYear < 1000 || schoolYear > 9999) {
            throw new IllegalArgumentException(
                    "El año escolar debe tener cuatro dígitos."
            );
        }

        this.schoolYear = schoolYear;
        this.grade = validateText(grade, "El grado", 60);
        this.name = validateText(name, "El nombre de la sección", 30);
        this.gradeKey = this.grade.toLowerCase(Locale.ROOT);
        this.nameKey = this.name.toLowerCase(Locale.ROOT);
    }

    private static String validateText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " es obligatorio.");
        }

        String normalized = value.strip();

        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(
                    field + " no debe superar " + maxLength + " caracteres."
            );
        }

        return normalized;
    }

    public Long getId() {
        return id;
    }

    public int getSchoolYear() {
        return schoolYear;
    }

    public String getGrade() {
        return grade;
    }

    public String getName() {
        return name;
    }
}