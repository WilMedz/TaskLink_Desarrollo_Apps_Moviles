package com.tasklink.backend.account;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import com.tasklink.backend.security.AcademicAccess;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountProvisioningService {
    private static final Logger LOG = LoggerFactory.getLogger(AccountProvisioningService.class);
    private final ObjectProvider<FirebaseApp> firebase;
    private final AcademicAccess access;
    private final UserAccountRepository accounts;

    public AccountProvisioningService(ObjectProvider<FirebaseApp> firebase, AcademicAccess access,
                                      UserAccountRepository accounts) {
        this.firebase = firebase;
        this.access = access;
        this.accounts = accounts;
    }

    public UserAccount create(Jwt actor, String email, String password, String name, AccountRole role) {
        access.requireRole(actor, AccountRole.ADMIN);
        var app = firebase.getIfAvailable();
        if (app == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Configura Firebase Admin en el servidor.");
        }
        var auth = FirebaseAuth.getInstance(app);
        final UserRecord record;
        try {
            record = auth.createUser(new UserRecord.CreateRequest().setEmail(email.strip())
                    .setPassword(password).setDisplayName(name.strip()));
        } catch (FirebaseAuthException error) {
            if (error.getAuthErrorCode() == AuthErrorCode.EMAIL_ALREADY_EXISTS) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado en Firebase.");
            }
            LOG.warn("Falló el alta de cuenta Firebase con código {}", error.getAuthErrorCode());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Firebase no pudo crear la cuenta.");
        }
        try {
            var account = new UserAccount(record.getUid(), role);
            account.setDisplayName(name.strip());
            account.setEmail(record.getEmail());
            return accounts.saveAndFlush(account);
        } catch (RuntimeException error) {
            try {
                auth.deleteUser(record.getUid());
            } catch (FirebaseAuthException cleanupError) {
                LOG.error("El alta de UID {} requiere reconciliación", record.getUid());
            }
            throw error;
        }
    }
}
