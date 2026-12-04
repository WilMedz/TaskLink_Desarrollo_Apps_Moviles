package com.tasklink.backend.account;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/accounts")
@PreAuthorize("@accountAuthorization.isAdmin(authentication)")
public class AdminAccountsController {

    private final UserAccountRepository repository;
    private final AccountManagementService managementService;

    public AdminAccountsController(
            UserAccountRepository repository,
            AccountManagementService managementService
    ) {
        this.repository = repository;
        this.managementService = managementService;
    }

    @GetMapping
    public AccountPageResponse list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        if (page < 0 || size < 1 || size > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La página debe ser mayor o igual a cero " +
                            "y el tamaño debe estar entre 1 y 50."
            );
        }

        Page<UserAccount> result = repository.findAll(
                PageRequest.of(
                        page,
                        size,
                        Sort.by("uid").ascending()
                )
        );

        List<AccountResponse> accounts = result.getContent()
                .stream()
                .map(this::toResponse)
                .toList();

        return new AccountPageResponse(
                accounts,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @PutMapping("/{uid}")
    public AccountResponse update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String uid,
            @Valid @RequestBody UpdateAccountRequest request
    ) {
        UserAccount account = managementService.updateAccount(
                jwt,
                uid,
                request.rol(),
                request.active()
        );

        return toResponse(account);
    }

    private AccountResponse toResponse(UserAccount account) {
        return new AccountResponse(
                account.getUid(),
                account.getRole().name(),
                account.isActive(),
                account.getDisplayName()
        );
    }

    public record UpdateAccountRequest(
            @NotNull AccountRole rol,
            @NotNull Boolean active
    ) {
    }

    public record AccountResponse(
            String uid,
            String rol,
            boolean active,
            String displayName
    ) {
    }

    public record AccountPageResponse(
            List<AccountResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }
}
