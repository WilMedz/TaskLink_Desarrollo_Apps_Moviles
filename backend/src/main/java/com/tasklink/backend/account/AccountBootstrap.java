package com.tasklink.backend.account;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(0)
@ConditionalOnProperty(
        name = "app.access.bootstrap-enabled",
        havingValue = "true"
)
public class AccountBootstrap implements ApplicationRunner {

    private final UserAccountRepository repository;
    private final Map<String, AccountRole> assignments;

    public AccountBootstrap(
            UserAccountRepository repository,
            @Value("${app.access.admin-uid:}") String adminUid,
            @Value("${app.access.docente-uid:}") String docenteUid,
            @Value("${app.access.estudiante-uid:}") String estudianteUid,
            @Value("${app.access.tutor-uid:}") String tutorUid
    ) {
        this.repository = repository;
        this.assignments = new LinkedHashMap<>();

        register(adminUid, AccountRole.ADMIN);
        register(docenteUid, AccountRole.DOCENTE);
        register(estudianteUid, AccountRole.ESTUDIANTE);
        register(tutorUid, AccountRole.TUTOR);
    }

    private void register(String value, AccountRole role) {
        String uid = value.trim();

        if (uid.isEmpty()) {
            return;
        }

        if (uid.length() > 128) {
            throw new IllegalArgumentException(
                    "Uno de los UID configurados supera 128 caracteres."
            );
        }

        if (assignments.putIfAbsent(uid, role) != null) {
            throw new IllegalArgumentException(
                    "Un mismo UID está configurado en más de un rol."
            );
        }
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (assignments.isEmpty()) {
            throw new IllegalStateException(
                    "La importación está activada, pero no hay UID configurados."
            );
        }

        for (Map.Entry<String, AccountRole> entry : assignments.entrySet()) {
            UserAccount existing = repository.findById(entry.getKey())
                    .orElse(null);

            if (existing == null) {
                repository.save(
                        new UserAccount(entry.getKey(), entry.getValue())
                );
            } else if (existing.getRole() != entry.getValue()) {
                throw new IllegalStateException(
                        "Una cuenta existente tiene otro rol. " +
                                "La importación no modificará su asignación."
                );
            }
        }
    }
}
