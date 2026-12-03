package com.tasklink.backend.academic;

import jakarta.persistence.*;

@Entity
@Table(name = "courses")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;
    @Column(name = "name_key", nullable = false, unique = true, length = 120)
    private String nameKey;

    protected Course() {
    }

    public Course(String name) {
        setName(name);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre del curso es obligatorio."
            );
        }

        String normalized = name.strip();

        if (normalized.length() > 120) {
            throw new IllegalArgumentException(
                    "El nombre del curso no debe superar 120 caracteres."
            );
        }

        this.name = normalized;
        this.nameKey = normalized.toLowerCase(java.util.Locale.ROOT);
    }
}