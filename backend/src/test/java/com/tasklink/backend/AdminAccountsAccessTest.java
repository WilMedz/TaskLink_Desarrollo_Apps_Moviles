package com.tasklink.backend;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminAccountsAccessTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository repository;

    @Test
    void requestWithoutAuthenticationReturns401() throws Exception {
        mockMvc.perform(get("/api/admin/accounts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void activeAdminCanReadAccounts() throws Exception {
        String uid = "test-admin-list";

        repository.saveAndFlush(
                new UserAccount(uid, AccountRole.ADMIN)
        );

        mockMvc.perform(
                        get("/api/admin/accounts")
                                .with(jwt().jwt(token -> token
                                        .subject(uid)
                                        .claim("email_verified", true)
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.content[*].uid", hasItem(uid))
                )
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").isNumber());
    }

    @Test
    void otherRolesCannotReadAccounts() throws Exception {
        for (AccountRole role : new AccountRole[]{
                AccountRole.DOCENTE,
                AccountRole.ESTUDIANTE,
                AccountRole.TUTOR
        }) {
            String uid = "test-denied-" + role.name();

            repository.saveAndFlush(
                    new UserAccount(uid, role)
            );

            mockMvc.perform(
                            get("/api/admin/accounts")
                                    .with(jwt().jwt(token -> token
                                            .subject(uid)
                                            .claim("email_verified", true)
                                    ))
                    )
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void unassignedAccountCannotReadAccounts() throws Exception {
        mockMvc.perform(
                        get("/api/admin/accounts")
                                .with(jwt().jwt(token -> token
                                        .subject("test-unassigned-admin")
                                        .claim("email_verified", true)
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void inactiveAdminCannotReadAccounts() throws Exception {
        String uid = "test-inactive-admin";

        UserAccount account =
                new UserAccount(uid, AccountRole.ADMIN);

        account.setActive(false);
        repository.saveAndFlush(account);

        mockMvc.perform(
                        get("/api/admin/accounts")
                                .with(jwt().jwt(token -> token
                                        .subject(uid)
                                        .claim("email_verified", true)
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void activeAdminCanReadAccountsWithoutEmailVerification() throws Exception {
        String uid = "test-unverified-admin";

        repository.saveAndFlush(
                new UserAccount(uid, AccountRole.ADMIN)
        );

        mockMvc.perform(
                        get("/api/admin/accounts")
                                .with(jwt().jwt(token -> token
                                        .subject(uid)
                                        .claim("email_verified", false)
                                ))
                )
                .andExpect(status().isOk());
    }

    @Test
    void claimedRoleDoesNotOverrideDatabaseRole() throws Exception {
        String uid = "test-false-admin";

        repository.saveAndFlush(
                new UserAccount(uid, AccountRole.ESTUDIANTE)
        );

        mockMvc.perform(
                        get("/api/admin/accounts")
                                .with(jwt().jwt(token -> token
                                        .subject(uid)
                                        .claim("email_verified", true)
                                        .claim("rol", "ADMIN")
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidPageSizeReturns400() throws Exception {
        String uid = "test-admin-pagination";

        repository.saveAndFlush(
                new UserAccount(uid, AccountRole.ADMIN)
        );

        mockMvc.perform(
                        get("/api/admin/accounts")
                                .param("size", "100")
                                .with(jwt().jwt(token -> token
                                        .subject(uid)
                                        .claim("email_verified", true)
                                ))
                )
                .andExpect(status().isBadRequest());
    }
}