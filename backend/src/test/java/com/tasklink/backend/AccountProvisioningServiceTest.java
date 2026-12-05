package com.tasklink.backend;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import com.tasklink.backend.account.AccountProvisioningService;
import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import com.tasklink.backend.security.AcademicAccess;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.jwt.Jwt;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountProvisioningServiceTest {

    @Mock
    private ObjectProvider<FirebaseApp> firebaseProvider;

    @Mock
    private FirebaseApp firebaseApp;

    @Mock
    private FirebaseAuth firebaseAuth;

    @Mock
    private AcademicAccess access;

    @Mock
    private UserAccountRepository accounts;

    @Test
    void registersExistingFirebaseEmailInLocalDatabase() throws Exception {
        String email = "existing@example.test";
        String uid = "existing-firebase-uid";
        FirebaseAuthException duplicate = mock(FirebaseAuthException.class);
        UserRecord firebaseUser = mock(UserRecord.class);
        when(duplicate.getAuthErrorCode()).thenReturn(AuthErrorCode.EMAIL_ALREADY_EXISTS);
        when(firebaseProvider.getIfAvailable()).thenReturn(firebaseApp);
        when(firebaseAuth.createUser(any(UserRecord.CreateRequest.class))).thenThrow(duplicate);
        when(firebaseAuth.getUserByEmail(email)).thenReturn(firebaseUser);
        when(firebaseUser.getUid()).thenReturn(uid);
        when(firebaseUser.getEmail()).thenReturn(email);
        when(firebaseUser.isDisabled()).thenReturn(false);
        when(accounts.findById(uid)).thenReturn(Optional.empty());
        when(accounts.saveAndFlush(any(UserAccount.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Jwt actor = Jwt.withTokenValue("admin-token")
                .header("alg", "RS256")
                .subject("admin-uid")
                .build();
        AccountProvisioningService service = new AccountProvisioningService(
                firebaseProvider,
                access,
                accounts
        );

        try (MockedStatic<FirebaseAuth> firebaseFactory = mockStatic(FirebaseAuth.class)) {
            firebaseFactory.when(() -> FirebaseAuth.getInstance(firebaseApp)).thenReturn(firebaseAuth);

            UserAccount account = service.create(
                    actor,
                    email,
                    "password123",
                    "Existing User",
                    AccountRole.ESTUDIANTE
            );

            assertEquals(uid, account.getUid());
            assertEquals(email, account.getEmail());
            assertEquals(AccountRole.ESTUDIANTE, account.getRole());
            assertEquals("Existing User", account.getDisplayName());
            verify(firebaseAuth, never()).deleteUser(uid);
        }
    }
}
