package com.tasklink.backend.family;

import com.tasklink.backend.push.AcademicNotifications;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccountRepository;
import com.tasklink.backend.api.ApiPage;
import com.tasklink.backend.security.AcademicAccess;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GuardianService {

    private final GuardianStudentLinkRepository links;
    private final GuardianNoticeRepository notices;
    private final UserAccountRepository accounts;
    private final AcademicAccess access;
    private final AcademicNotifications notifications;

    public GuardianService(
            GuardianStudentLinkRepository links, GuardianNoticeRepository notices,
            UserAccountRepository accounts, AcademicAccess access, AcademicNotifications notifications
    ) {
        this.links = links;
        this.notices = notices;
        this.accounts = accounts;
        this.access = access;
        this.notifications = notifications;
    }

    @Transactional
    public Link link(Jwt jwt, String guardianUid, String studentUid) {
        access.requireRole(jwt, AccountRole.ADMIN);
        var guardian = accounts.findByUidForUpdate(guardianUid)
                .filter(account -> account.isActive() && account.getRole() == AccountRole.TUTOR)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El tutor activo no existe."));
        var student = accounts.findById(studentUid)
                .filter(account -> account.isActive() && account.getRole() == AccountRole.ESTUDIANTE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El estudiante activo no existe."));
        if (links.existsByGuardian_UidAndStudent_Uid(guardianUid, studentUid)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El vínculo ya está registrado.");
        }
        return toLink(links.save(new GuardianStudentLink(guardian, student)));
    }

    @Transactional
    public void unlink(Jwt jwt, long id) {
        access.requireRole(jwt, AccountRole.ADMIN);
        links.delete(links.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El vínculo no existe.")));
    }

    @Transactional(readOnly = true)
    public ApiPage<Link> listLinks(Jwt jwt, int page, int size) {
        access.requireRole(jwt, AccountRole.ADMIN);
        return ApiPage.from(links.findAllByOrderByIdAsc(ApiPage.request(page, size)).map(GuardianService::toLink));
    }

    @Transactional(readOnly = true)
    public List<Child> children(Jwt jwt) {
        access.requireRole(jwt, AccountRole.TUTOR);
        return links.findByGuardian_UidOrderByIdAsc(jwt.getSubject()).stream()
                .map(GuardianStudentLink::getStudent)
                .filter(student -> student.isActive() && student.getRole() == AccountRole.ESTUDIANTE)
                .map(student -> new Child(student.getUid(), student.getDisplayName()))
                .toList();
    }

    @Transactional
    public NoticeDelivery sendNotice(Jwt jwt, long assignmentId, String studentUid, String message) {
        var assignment = access.ownedAssignment(jwt, assignmentId);
        access.enrolledStudent(assignment, studentUid);
        var recipients = links.findByStudent_UidOrderByIdAsc(studentUid).stream()
                .filter(link -> link.getGuardian().isActive() && link.getGuardian().getRole() == AccountRole.TUTOR)
                .toList();
        if (recipients.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El estudiante no tiene un tutor activo vinculado.");
        }
        var delivery = notices.saveAll(recipients.stream()
                .map(link -> new GuardianNotice(assignment, link, message)).toList());
        delivery.forEach(notice -> notifications.guardianNotice(notice.getStudent(), notice.getGuardian()));
        return new NoticeDelivery(delivery.stream().map(GuardianNotice::getId).toList());
    }

    @Transactional(readOnly = true)
    public ApiPage<Notice> listNotices(Jwt jwt, int page, int size) {
        access.requireRole(jwt, AccountRole.TUTOR);
        return ApiPage.from(notices.findForGuardian(jwt.getSubject(), ApiPage.request(page, size))
                .map(GuardianService::toNotice));
    }

    @Transactional(readOnly = true)
    public List<Notice> listNoticesForTeacher(Jwt jwt, long assignmentId) {
        access.ownedAssignment(jwt, assignmentId);
        return notices.findByAssignment_IdOrderBySentAtDescIdDesc(assignmentId).stream()
                .map(GuardianService::toNotice)
                .toList();
    }

    @Transactional
    public Notice markRead(Jwt jwt, long noticeId, String guardianReply) {
        access.requireRole(jwt, AccountRole.TUTOR);
        String normalizedReply = guardianReply == null ? "" : guardianReply.strip();
        if (normalizedReply.isEmpty() || normalizedReply.length() > 2000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La respuesta del tutor debe tener entre 1 y 2000 caracteres."
            );
        }
        String uid = jwt.getSubject();
        notices.reply(noticeId, uid, normalizedReply, Instant.now());
        return notices.findForGuardianById(noticeId, uid)
                .map(GuardianService::toNotice)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El aviso no está disponible."));
    }

    private static Link toLink(GuardianStudentLink link) {
        return new Link(link.getId(), link.getGuardian().getUid(), link.getStudent().getUid(), link.getLinkedAt());
    }

    private static Notice toNotice(GuardianNotice notice) {
        return new Notice(
                notice.getId(), notice.getAssignment().getId(), notice.getStudent().getUid(),
                notice.getGuardian().getUid(), notice.getMessage(), notice.getSentAt(), notice.getReadAt(),
                notice.getGuardianReply(), notice.getRepliedAt()
        );
    }

    public record Link(long id, String guardianUid, String studentUid, Instant linkedAt) {}
    public record Child(String studentUid, String displayName) {}
    public record NoticeDelivery(List<Long> noticeIds) {}
    public record Notice(
            long id, long assignmentId, String studentUid, String guardianUid, String message, Instant sentAt,
            Instant readAt, String guardianReply, Instant repliedAt
    ) {}
}
