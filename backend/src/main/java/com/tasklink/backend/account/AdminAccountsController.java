package com.tasklink.backend.account;

import com.tasklink.backend.audit.AuditReason;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/accounts")
@PreAuthorize("@accountAuthorization.isActiveAdmin(authentication)")
public class AdminAccountsController {

    private final UserAccountRepository repository;
    private final AccountManagementService managementService;
    private final AccountProvisioningService provisioning;

    public AdminAccountsController(
            UserAccountRepository repository,
            AccountManagementService managementService, AccountProvisioningService provisioning
    ) {
        this.repository = repository;
        this.managementService = managementService;
        this.provisioning = provisioning;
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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateAccountRequest request) {
        return toResponse(provisioning.create(jwt, request.email(), request.password(), request.displayName(), request.rol()));
    }

    @RequestMapping(path = "/{uid}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public AccountResponse update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String uid,
            @Valid @RequestBody UpdateAccountRequest request
    ) {
        UserAccount account = managementService.updateAccount(
                jwt,
                uid,
                request.rol(),
                request.active(),
                request.displayName(),
                request.reason()
        );

        return toResponse(account);
    }

    @DeleteMapping("/{uid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String uid,
            @Valid @RequestBody AuditReason request
    ) {
        managementService.deleteAccount(jwt, uid, request.reason());
    }

    private AccountResponse toResponse(UserAccount account) {
        return new AccountResponse(
                account.getUid(),
                account.getRole().name(),
                account.isActive(),
                account.getDisplayName(),
                account.getEmail()
        );
    }

    public record CreateAccountRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 128) String password,
            @NotBlank @Size(max = 120) String displayName,
            @NotNull AccountRole rol
    ) {}

    public record UpdateAccountRequest(
            @JsonAlias("role")
            @NotNull AccountRole rol,
            @NotNull Boolean active,
            @JsonAlias("fullName")
            @Size(max = 120) String displayName,
            @Size(max = 1000) String reason
    ) {
    }

    public record AccountResponse(
            String uid,
            String rol,
            boolean active,
            String displayName,
            String email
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
