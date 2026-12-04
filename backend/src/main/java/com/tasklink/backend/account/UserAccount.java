package com.tasklink.backend.account;

import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_accounts")
public class UserAccount {

    @Id
    @Column(
            name = "firebase_uid",
            nullable = false,
            updatable = false,
            length = 128
    )
    private String uid;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_role", nullable = false, length = 16)
    private AccountRole role;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "display_name", length = 120)
    private String displayName;

    @Column(length = 254)
    private String email;

    protected UserAccount() {
    }

    public UserAccount(String uid, AccountRole role) {
        if (uid == null || uid.isBlank() || uid.length() > 128) {
            throw new IllegalArgumentException("El UID no es válido.");
        }

        this.uid = uid;
        this.role = Objects.requireNonNull(role);
        this.active = true;
    }

    public String getUid() {
        return uid;
    }

    public AccountRole getRole() {
        return role;
    }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email; }

    public boolean isActive() {
        return active;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
    public void setRole(AccountRole role) {
        this.role = Objects.requireNonNull(role);
    }
}
