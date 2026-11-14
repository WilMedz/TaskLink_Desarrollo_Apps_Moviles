package com.tasklink.backend;

import com.tasklink.backend.account.AccessController;
import com.tasklink.backend.account.AccountBootstrap;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AccountAccessPersistenceTest {

    @Autowired
    private UserAccountRepository repository;

    @Autowired
    private AccessController controller;

    @Autowired
    private EntityManager entityManager;

    @Test
    void persistsAndReadsEveryRole() {
        for (AccountRole role : AccountRole.values()) {
            String uid = "test-role-" + role.name();

            repository.saveAndFlush(new UserAccount(uid, role));
            entityManager.clear();

            UserAccount stored = repository.findById(uid).orElseThrow();

            assertEquals(role, stored.getRole());
            assertTrue(stored.isActive());

            var response = controller.access(token(uid, true));

            assertEquals(uid, response.uid());
            assertEquals(role.name(), response.rol());
            assertTrue(response.emailVerified());
        }
    }

    @Test
    void rejectsAnUnassignedAccount() {
        assertForbidden(() ->
                controller.access(token("test-unassigned", true))
        );
    }

    @Test
    void rejectsAnUnverifiedEmail() {
        repository.saveAndFlush(
                new UserAccount("test-unverified", AccountRole.ADMIN)
        );

        assertForbidden(() ->
                controller.access(token("test-unverified", false))
        );
    }

    @Test
    void rejectsAnInactiveAccount() {
        UserAccount account =
                new UserAccount("test-inactive", AccountRole.DOCENTE);

        account.setActive(false);
        repository.saveAndFlush(account);

        assertForbidden(() ->
                controller.access(token("test-inactive", true))
        );
    }

    @Test
    void repeatedImportDoesNotDuplicateAccounts() {
        long initialCount = repository.count();

        AccountBootstrap bootstrap = new AccountBootstrap(
                repository,
                "test-bootstrap",
                "",
                "",
                ""
        );

        bootstrap.run(null);
        bootstrap.run(null);

        assertEquals(initialCount + 1, repository.count());
    }

    @Test
    void importDoesNotReplaceAnExistingRole() {
        repository.saveAndFlush(
                new UserAccount("test-existing", AccountRole.ADMIN)
        );

        AccountBootstrap bootstrap = new AccountBootstrap(
                repository,
                "",
                "test-existing",
                "",
                ""
        );

        assertThrows(
                IllegalStateException.class,
                () -> bootstrap.run(null)
        );

        assertEquals(
                AccountRole.ADMIN,
                repository.findById("test-existing")
                        .orElseThrow()
                        .getRole()
        );
    }

    private Jwt token(String uid, boolean verified) {
        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject(uid)
                .claim("email_verified", verified)
                .build();
    }

    private void assertForbidden(Runnable action) {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                action::run
        );

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }
}