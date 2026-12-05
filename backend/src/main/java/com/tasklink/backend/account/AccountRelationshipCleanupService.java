package com.tasklink.backend.account;

import com.tasklink.backend.push.AcademicNotifications;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountRelationshipCleanupService {

    private final JdbcTemplate jdbc;
    private final AcademicNotifications notifications;

    public AccountRelationshipCleanupService(JdbcTemplate jdbc, AcademicNotifications notifications) {
        this.jdbc = jdbc;
        this.notifications = notifications;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteFor(String uid) {
        notifications.deleteAccountData(uid);

        jdbc.update("""
                delete from guardian_notices
                where student_uid = ? or guardian_uid = ?
                   or teaching_assignment_id in (
                       select id from teaching_assignments where teacher_uid = ?
                   )
                """, uid, uid, uid);
        jdbc.update("""
                delete from absence_justifications
                where guardian_uid = ?
                   or attendance_id in (
                       select id from attendance_records
                       where student_uid = ?
                          or teaching_assignment_id in (
                              select id from teaching_assignments where teacher_uid = ?
                          )
                   )
                """, uid, uid, uid);
        jdbc.update("""
                update absence_justifications
                set approved_by_uid = null, approved_at = null
                where approved_by_uid = ?
                """, uid);
        jdbc.update("""
                delete from task_submission_attachments
                where submission_id in (
                    select submission.id
                    from task_submissions submission
                    where submission.student_uid = ?
                       or submission.task_id in (
                           select task.id
                           from academic_tasks task
                           join teaching_assignments assignment
                             on assignment.id = task.teaching_assignment_id
                           where assignment.teacher_uid = ?
                       )
                )
                """, uid, uid);
        jdbc.update("""
                delete from task_submissions
                where student_uid = ?
                   or task_id in (
                       select task.id
                       from academic_tasks task
                       join teaching_assignments assignment
                         on assignment.id = task.teaching_assignment_id
                       where assignment.teacher_uid = ?
                   )
                """, uid, uid);
        jdbc.update("""
                delete from academic_tasks
                where teaching_assignment_id in (
                    select id from teaching_assignments where teacher_uid = ?
                )
                """, uid);
        jdbc.update("""
                delete from course_materials
                where teaching_assignment_id in (
                    select id from teaching_assignments where teacher_uid = ?
                )
                """, uid);
        jdbc.update("""
                delete from class_schedules
                where teaching_assignment_id in (
                    select id from teaching_assignments where teacher_uid = ?
                )
                """, uid);
        jdbc.update("""
                delete from attendance_records
                where student_uid = ?
                   or teaching_assignment_id in (
                       select id from teaching_assignments where teacher_uid = ?
                   )
                """, uid, uid);
        jdbc.update("""
                delete from incident_records
                where student_uid = ?
                   or teaching_assignment_id in (
                       select id from teaching_assignments where teacher_uid = ?
                   )
                """, uid, uid);
        jdbc.update("delete from student_enrollments where student_uid = ?", uid);
        jdbc.update("""
                delete from guardian_student_links
                where guardian_uid = ? or student_uid = ?
                """, uid, uid);
        jdbc.update("delete from teaching_assignments where teacher_uid = ?", uid);
    }
}
