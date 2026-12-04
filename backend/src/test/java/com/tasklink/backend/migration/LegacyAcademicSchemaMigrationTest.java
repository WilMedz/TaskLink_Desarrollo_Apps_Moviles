package com.tasklink.backend.migration;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LegacyAcademicSchemaMigrationTest {

    @TempDir
    Path databaseDirectory;

    @Test
    void adoptsExistingFileAndPreservesIdsGradesAndAttachments() {
        var dataSource = new DriverManagerDataSource(
                "jdbc:h2:file:" + databaseDirectory.resolve("tasklink-legacy").toAbsolutePath(), "sa", ""
        );
        Flyway.configure().dataSource(dataSource).target("1").load().migrate();
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("drop table \"flyway_schema_history\"");
        jdbc.update("""
                insert into user_accounts (firebase_uid, account_role, active, display_name)
                values ('legacy-student', 'ESTUDIANTE', true, 'Alumna de prueba'),
                       ('legacy-teacher', 'DOCENTE', true, 'Docente de prueba')
                """);
        jdbc.update("insert into courses (id, name, name_key) values (11, 'Ciencias', 'ciencias')");
        jdbc.update("""
                insert into school_sections (id, school_year, grade, name, grade_key, name_key)
                values (21, 2026, '4', 'A', '4', 'a')
                """);
        jdbc.update("""
                insert into teaching_assignments (id, teacher_uid, course_id, section_id)
                values (31, 'legacy-teacher', 11, 21)
                """);
        jdbc.update("""
                insert into student_enrollments (id, student_uid, section_id)
                values (41, 'legacy-student', 21)
                """);
        jdbc.update("""
                insert into academic_tasks (id, teaching_assignment_id, title, description, due_date, status)
                values (51, 31, 'Tarea anterior', '', date '2026-05-20', 'PUBLICADA')
                """);
        jdbc.update("""
                insert into task_submissions (id, task_id, student_uid, comment, submitted_at, status, grade, feedback)
                values (61, 51, 'legacy-student', 'Enviado', current_timestamp, 'ENTREGADA', 18, 'Buen trabajo')
                """);
        byte[] content = "%PDF-1.7 legacy content".getBytes(StandardCharsets.US_ASCII);
        jdbc.update("insert into task_submission_attachments values (61, 'tarea.pdf', ?)", content);

        Flyway.configure().dataSource(dataSource).baselineOnMigrate(true).baselineVersion("0")
                .target("3").load().migrate();
        jdbc.update("""
                insert into incident_records (id, teaching_assignment_id, student_uid, description, recorded_at)
                values (71, 31, 'legacy-student', 'Incidencia previa', timestamp with time zone '2026-05-20 12:00:00+00')
                """);

        Flyway migration = Flyway.configure()
                .dataSource(dataSource)
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load();
        migration.migrate();

        assertEquals("2026", jdbc.queryForObject("select school_period from school_sections where id = 21", String.class));
        assertEquals(21L, jdbc.queryForObject("select section_id from teaching_assignments where id = 31", Long.class));
        assertEquals(21L, jdbc.queryForObject("select section_id from student_enrollments where id = 41", Long.class));
        assertEquals(18, jdbc.queryForObject("select grade from task_submissions where id = 61", Integer.class));
        assertEquals("Buen trabajo", jdbc.queryForObject("select feedback from task_submissions where id = 61", String.class));
        assertArrayEquals(content, jdbc.queryForObject(
                "select content from task_submission_attachments where submission_id = 61", byte[].class
        ));
        assertEquals(java.time.LocalDate.of(2026, 5, 20), jdbc.queryForObject(
                "select incident_date from incident_records where id = 71", java.time.LocalDate.class
        ));

        String insertPeriod = """
                insert into school_sections (school_year, school_period, grade, name, grade_key, name_key)
                values (2026, ?, '4', 'A', '4', 'a')
                """;
        assertEquals(1, jdbc.update(insertPeriod, "2026-1"));
        assertEquals(1, jdbc.update(insertPeriod, "2026-2"));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(insertPeriod, "2026-2"));
        assertEquals(0, migration.migrate().migrationsExecuted);
    }
}
