package com.tasklink.backend;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import com.tasklink.backend.audit.AuditLog;
import com.tasklink.backend.audit.AuditLogRepository;
import org.springframework.data.domain.PageRequest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminAccountsUpdateTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository repository;

    @Autowired
    private AuditLogRepository auditLogs;

    @Test
    void adminCanChangeAnotherAccountsRole() throws Exception {
        create("update-admin", AccountRole.ADMIN);
        create("update-student", AccountRole.ESTUDIANTE);

        update(
                "update-admin",
                "update-student",
                AccountRole.DOCENTE,
                true
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("DOCENTE"))
                .andExpect(jsonPath("$.active").value(true));

        assertEquals(
                AccountRole.DOCENTE,
                repository.findById("update-student")
                        .orElseThrow()
                        .getRole()
        );
    }

    @Test
    void adminCanDeactivateAndReactivateAnotherAccount() throws Exception {
        create("status-admin", AccountRole.ADMIN);
        create("status-student", AccountRole.ESTUDIANTE);

        update(
                "status-admin",
                "status-student",
                AccountRole.ESTUDIANTE,
                false
        ).andExpect(status().isOk());

        assertFalse(
                repository.findById("status-student")
                        .orElseThrow()
                        .isActive()
        );

        update(
                "status-admin",
                "status-student",
                AccountRole.ESTUDIANTE,
                true
        ).andExpect(status().isOk());

        assertTrue(
                repository.findById("status-student")
                        .orElseThrow()
                        .isActive()
        );
    }

    @Test
    void adminCanUpdateFullNameAndRoleAliasesAndTheChangeIsAudited() throws Exception {
        create("alias-admin", AccountRole.ADMIN);
        create("alias-target", AccountRole.ESTUDIANTE);

        mockMvc.perform(
                        put("/api/admin/accounts/{uid}", "alias-target")
                                .with(jwt().jwt(token -> token
                                        .subject("alias-admin")
                                        .claim("email_verified", true)
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "fullName": "Nombre actualizado",
                                          "role": "DOCENTE",
                                          "active": true,
                                          "reason": "Corrección solicitada por soporte"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Nombre actualizado"))
                .andExpect(jsonPath("$.rol").value("DOCENTE"));

        AuditLog entry = auditLogs.findAllByOrderByRecordedAtDescIdDesc(PageRequest.of(0, 20))
                .getContent().stream()
                .filter(log -> "alias-target".equals(log.getEntityUid()))
                .findFirst()
                .orElseThrow();
        assertEquals(AuditLog.EntityType.USER_ACCOUNT, entry.getEntityType());
        assertEquals(AuditLog.Action.EDITAR, entry.getAction());
        assertEquals("Corrección solicitada por soporte", entry.getReason());
    }

    @Test
    void activeAdminCanUpdateAccountsWithoutEmailVerificationClaim() throws Exception {
        create("unverified-update-admin", AccountRole.ADMIN);
        create("unverified-update-target", AccountRole.ESTUDIANTE);

        mockMvc.perform(
                        put("/api/admin/accounts/{uid}", "unverified-update-target")
                                .with(jwt().jwt(token -> token.subject("unverified-update-admin")))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "role": "DOCENTE",
                                          "active": true,
                                          "reason": "Actualización verificada por rol de cuenta"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("DOCENTE"));
    }

    @Test
    void adminCanUpdateTheirOwnNameWithoutChangingTheirRoleOrStatus() throws Exception {
        create("self-name-admin", AccountRole.ADMIN);

        mockMvc.perform(
                        put("/api/admin/accounts/{uid}", "self-name-admin")
                                .with(jwt().jwt(token -> token
                                        .subject("self-name-admin")
                                        .claim("email_verified", true)
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "fullName": "Nombre del administrador",
                                          "role": "ADMIN",
                                          "active": true
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Nombre del administrador"));

        UserAccount administrator = repository.findById("self-name-admin").orElseThrow();
        assertEquals(AccountRole.ADMIN, administrator.getRole());
        assertTrue(administrator.isActive());
    }

    @Test
    void adminCannotDeactivateTheirOwnAccount() throws Exception {
        create("self-status-admin", AccountRole.ADMIN);

        update(
                "self-status-admin",
                "self-status-admin",
                AccountRole.ADMIN,
                false
        ).andExpect(status().isForbidden());

        assertTrue(
                repository.findById("self-status-admin")
                        .orElseThrow()
                        .isActive()
        );
    }

    @Test
    void adminCannotChangeTheirOwnRole() throws Exception {
        create("self-role-admin", AccountRole.ADMIN);

        update(
                "self-role-admin",
                "self-role-admin",
                AccountRole.ESTUDIANTE,
                true
        ).andExpect(status().isForbidden());

        assertEquals(
                AccountRole.ADMIN,
                repository.findById("self-role-admin")
                        .orElseThrow()
                        .getRole()
        );
    }

    @Test
    void otherRolesCannotModifyAccounts() throws Exception {
        create("protected-target", AccountRole.ESTUDIANTE);

        for (AccountRole role : new AccountRole[]{
                AccountRole.DOCENTE,
                AccountRole.ESTUDIANTE,
                AccountRole.TUTOR
        }) {
            String actorUid = "update-denied-" + role.name();
            create(actorUid, role);

            update(
                    actorUid,
                    "protected-target",
                    AccountRole.ADMIN,
                    false
            ).andExpect(status().isForbidden());
        }

        UserAccount target = repository.findById("protected-target")
                .orElseThrow();

        assertEquals(AccountRole.ESTUDIANTE, target.getRole());
        assertTrue(target.isActive());
    }

    @Test
    void missingAccountReturns404() throws Exception {
        create("missing-target-admin", AccountRole.ADMIN);

        update(
                "missing-target-admin",
                "account-does-not-exist",
                AccountRole.DOCENTE,
                true
        ).andExpect(status().isNotFound());
    }

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(
                        put("/api/admin/accounts/any-account")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "rol": "DOCENTE",
                                          "active": true
                                        }
                                        """)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void incompleteRequestReturns400() throws Exception {
        create("invalid-request-admin", AccountRole.ADMIN);
        create("invalid-request-target", AccountRole.ESTUDIANTE);

        mockMvc.perform(
                        put(
                                "/api/admin/accounts/{uid}",
                                "invalid-request-target"
                        )
                                .with(jwt().jwt(token -> token
                                        .subject("invalid-request-admin")
                                        .claim("email_verified", true)
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "rol": "DOCENTE"
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());

        assertEquals(
                AccountRole.ESTUDIANTE,
                repository.findById("invalid-request-target")
                        .orElseThrow()
                        .getRole()
        );
    }

    private void create(String uid, AccountRole role) {
        repository.saveAndFlush(new UserAccount(uid, role));
    }

    private ResultActions update(
            String actorUid,
            String targetUid,
            AccountRole role,
            boolean active
    ) throws Exception {
        String body = """
                {
                  "rol": "%s",
                  "active": %s
                }
                """.formatted(role.name(), active);

        return mockMvc.perform(
                put("/api/admin/accounts/{uid}", targetUid)
                        .with(jwt().jwt(token -> token
                                .subject(actorUid)
                                .claim("email_verified", true)
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
        );
    }
}