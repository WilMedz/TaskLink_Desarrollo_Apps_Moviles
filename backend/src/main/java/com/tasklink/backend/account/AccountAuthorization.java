package com.tasklink.backend.account;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component("accountAuthorization")
public class AccountAuthorization {

    private final UserAccountRepository repository;

    public AccountAuthorization(UserAccountRepository repository) {
        this.repository = repository;
    }

    public boolean isAdmin(Authentication authentication) {
        Jwt jwt = authenticatedJwt(authentication);
        return jwt != null
                && Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))
                && isActiveAdmin(jwt);
    }

    public boolean isActiveAdmin(Authentication authentication) {
        Jwt jwt = authenticatedJwt(authentication);
        return jwt != null && isActiveAdmin(jwt);
    }

    private boolean isActiveAdmin(Jwt jwt) {
        return repository.findById(jwt.getSubject())
                .map(account ->
                        account.isActive()
                                && account.getRole() == AccountRole.ADMIN
                )
                .orElse(false);
    }

    private Jwt authenticatedJwt(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Jwt jwt)
                || jwt.getSubject() == null
                || jwt.getSubject().isBlank()) {
            return null;
        }
        return jwt;
    }
}