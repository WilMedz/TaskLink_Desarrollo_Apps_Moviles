package com.tasklink.backend;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import com.tasklink.backend.audit.AuditLog;
import com.tasklink.backend.audit.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminAccountsDeletionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository accounts;

    @Autowired
    private AuditLogRepository auditLogs;

    @Test
    void adminCanDeleteAnotherAccountAndTheUidIsAudited() throws Exception {
        create("delete-admin", AccountRole.ADMIN);
        create("delete-target", AccountRole.TUTOR);

        mockMvc.perform(
                        delete("/api/admin/accounts/{uid}", "delete-target")
                                .with(jwt().jwt(token -> token
                                        .subject("delete-admin")
                                        .claim("email_verified", true)
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"reason":"Cuenta duplicada"}
                                        """)
                )
                .andExpect(status().isNoContent());

        assertFalse(accounts.existsById("delete-target"));
        AuditLog entry = auditLogs.findAllByOrderByRecordedAtDescIdDesc(PageRequest.of(0, 20))
                .getContent().stream()
                .filter(log -> "delete-target".equals(log.getEntityUid()))
                .findFirst()
                .orElseThrow();
        assertEquals(AuditLog.EntityType.USER_ACCOUNT, entry.getEntityType());
        assertEquals(AuditLog.Action.ELIMINAR, entry.getAction());
        assertEquals("Cuenta duplicada", entry.getReason());
    }

    @Test
    void administratorCannotDeleteTheirOwnAccount() throws Exception {
        create("delete-self-admin", AccountRole.ADMIN);

        mockMvc.perform(
                        delete("/api/admin/accounts/{uid}", "delete-self-admin")
                                .with(jwt().jwt(token -> token
                                        .subject("delete-self-admin")
                                        .claim("email_verified", true)
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"reason":"Prueba de protección"}
                                        """)
                )
                .andExpect(status().isForbidden());

        assertTrue(accounts.existsById("delete-self-admin"));
    }

    @Test
    void requestWithoutReasonIsRejected() throws Exception {
        create("delete-validation-admin", AccountRole.ADMIN);
        create("delete-validation-target", AccountRole.TUTOR);

        mockMvc.perform(
                        delete("/api/admin/accounts/{uid}", "delete-validation-target")
                                .with(jwt().jwt(token -> token
                                        .subject("delete-validation-admin")
                                        .claim("email_verified", true)
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isBadRequest());

        assertTrue(accounts.existsById("delete-validation-target"));
    }

    private void create(String uid, AccountRole role) {
        accounts.saveAndFlush(new UserAccount(uid, role));
    }
}
