package com.tasklink.backend.push;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.AndroidNotification;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.Notification;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccountRepository;
import com.tasklink.backend.family.GuardianStudentLinkRepository;
import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AcademicPushDispatcher {
    private static final Logger LOG = LoggerFactory.getLogger(AcademicPushDispatcher.class);
    private final JdbcTemplate jdbc;
    private final ObjectProvider<FirebaseApp> firebase;
    private final UserAccountRepository accounts;
    private final GuardianStudentLinkRepository links;
    private final AcademicNotifications notifications;

    public AcademicPushDispatcher(JdbcTemplate jdbc, ObjectProvider<FirebaseApp> firebase, UserAccountRepository accounts,
                                  GuardianStudentLinkRepository links, AcademicNotifications notifications) {
        this.jdbc = jdbc;
        this.firebase = firebase;
        this.accounts = accounts;
        this.links = links;
        this.notifications = notifications;
    }

    @Scheduled(fixedDelay = 5000)
    public void dispatch() {
        var app = firebase.getIfAvailable();
        if (app == null) return;
        var messaging = FirebaseMessaging.getInstance(app);
        var notices = jdbc.query("""
                select id, recipient_uid, recipient_role, student_uid, kind, title, message
                from tasklink_notice where not delivered and attempts < 8 and next_attempt_at <= current_timestamp
                order by id limit 20
                """, (row, index) -> new Pending(row.getLong("id"), row.getString("recipient_uid"),
                AccountRole.valueOf(row.getString("recipient_role")), row.getString("student_uid"),
                row.getString("kind"), row.getString("title"), row.getString("message")));
        notices.forEach(notice -> send(notice, messaging));
    }

    private void send(Pending notice, FirebaseMessaging messaging) {
        int claimed = jdbc.update("""
                update tasklink_notice set attempts = attempts + 1, next_attempt_at = ?
                where id = ? and not delivered and attempts < 8 and next_attempt_at <= current_timestamp
                """, OffsetDateTime.now().plusMinutes(2), notice.id());
        if (claimed == 0) return;
        if (!eligible(notice)) {
            delivered(notice.id());
            return;
        }
        boolean retry = false;
        var tokens = jdbc.queryForList(
                "select token_value from tasklink_push_device where uid = ?", String.class, notice.uid());
        for (String token : tokens) {
            if (!eligible(notice) || !stillRegistered(notice.uid(), token)) continue;
            try {
                messaging.send(Message.builder().setToken(token)
                        .setNotification(Notification.builder().setTitle(notice.title()).setBody(notice.message()).build())
                        .setAndroidConfig(AndroidConfig.builder().setTtl(300_000)
                                .setNotification(AndroidNotification.builder().setTag("tasklink-" + notice.id()).build())
                                .build())
                        .putData("kind", notice.kind()).putData("noticeId", Long.toString(notice.id()))
                        .putData("recipientUid", notice.uid()).putData("recipientRole", notice.role().name()).build());
            } catch (FirebaseMessagingException e) {
                if (e.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) {
                    notifications.unregister(notice.uid(), token);
                } else {
                    retry = true;
                    LOG.warn("Falló push académico id={} código={}", notice.id(), e.getMessagingErrorCode());
                }
            }
        }
        if (!retry) delivered(notice.id());
    }

    private boolean eligible(Pending notice) {
        boolean active = accounts.findById(notice.uid())
                .filter(account -> account.isActive() && account.getRole() == notice.role()).isPresent();
        return active && (notice.studentUid() == null
                || (links.existsByGuardian_UidAndStudent_Uid(notice.uid(), notice.studentUid())
                && accounts.findById(notice.studentUid())
                    .filter(student -> student.isActive() && student.getRole() == AccountRole.ESTUDIANTE).isPresent()));
    }

    private boolean stillRegistered(String uid, String token) {
        return !jdbc.queryForList("select uid from tasklink_push_device where uid = ? and token_value = ?",
                String.class, uid, token).isEmpty();
    }

    private void delivered(long id) {
        jdbc.update("update tasklink_notice set delivered = true where id = ?", id);
    }

    private record Pending(long id, String uid, AccountRole role, String studentUid, String kind,
                           String title, String message) {}
}
