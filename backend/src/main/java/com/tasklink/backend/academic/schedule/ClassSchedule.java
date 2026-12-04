package com.tasklink.backend.academic.schedule;

import com.tasklink.backend.academic.TeachingAssignment;
import jakarta.persistence.*;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Objects;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "class_schedules", uniqueConstraints = @UniqueConstraint(
        name = "uk_class_schedule_assignment_start",
        columnNames = {"teaching_assignment_id", "day_of_week", "start_time"}
))
public class ClassSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teaching_assignment_id", nullable = false)
    private TeachingAssignment assignment;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "day_of_week", nullable = false, length = 9)
    private DayOfWeek dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(nullable = false, length = 80)
    private String room;

    protected ClassSchedule() {}

    public ClassSchedule(
            TeachingAssignment assignment, DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime, String room
    ) {
        this.assignment = Objects.requireNonNull(assignment);
        changeSlot(dayOfWeek, startTime, endTime, room);
    }

    void changeSlot(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime, String room) {
        if (dayOfWeek == null || startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("Elige un día y una hora de inicio anterior a la hora de fin.");
        }
        String normalizedRoom = room == null ? "" : room.strip();
        if (normalizedRoom.isEmpty() || normalizedRoom.length() > 80) {
            throw new IllegalArgumentException("El aula debe tener entre 1 y 80 caracteres.");
        }
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.room = normalizedRoom;
    }

    public Long getId() { return id; }
    public TeachingAssignment getAssignment() { return assignment; }
    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public String getRoom() { return room; }
}
