package com.example.tasklink.data.remote;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.example.tasklink.TaskLinkApp;
import com.example.tasklink.data.local.SecureStorage;
import com.example.tasklink.util.SessionManager;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GetTokenResult;

import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class AuthInterceptor implements Interceptor {

    private final SecureStorage storage;
    private final FirebaseAuth auth;
    private final Handler mainHandler;

    public AuthInterceptor(SecureStorage storage) {
        this.storage = storage;
        this.auth = FirebaseAuth.getInstance();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();

        // acceso anterior no  recibe un token de sesión
        if (original.url().encodedPath().endsWith("/auth/login")) {
            return chain.proceed(original);
        }

        String sessionMarker = storage.getToken();
        String uid = storage.getFirebaseUid();

        //consultas públicas sin  sesión local
        if (
                sessionMarker == null
                        || sessionMarker.trim().isEmpty()
                        || uid == null
                        || uid.trim().isEmpty()
        ) {
            return chain.proceed(original);
        }

        FirebaseUser user = auth.getCurrentUser();

        if (user == null || !uid.equals(user.getUid())) {
            closeSessionIfUnchanged(uid, sessionMarker);

            throw new IOException(
                    "La sesión ya no está disponible. Inicia sesión nuevamente."
            );
        }

        String token = obtainToken(
                user,
                false,
                uid,
                sessionMarker
        );

        ensureSameSession(uid, sessionMarker);

        Response response = chain.proceed(
                authorizedRequest(original, token)
        );

        if (response.code() != 401) {
            return response;
        }

        // cerrar primera respuesta antes de  otro intento
        response.close();

        // renovación una sola vez.
        String refreshedToken = obtainToken(
                user,
                true,
                uid,
                sessionMarker
        );

        ensureSameSession(uid, sessionMarker);

        Response retryResponse = chain.proceed(
                authorizedRequest(original, refreshedToken)
        );

        if (retryResponse.code() == 401) {
            closeSessionIfUnchanged(uid, sessionMarker);
        }

        return retryResponse;
    }

    private Request authorizedRequest(
            Request original,
            String token
    ) {
        return original.newBuilder()
                .header("Authorization", "Bearer " + token)
                .build();
    }

    private String obtainToken(
            FirebaseUser user,
            boolean forceRefresh,
            String uid,
            String sessionMarker
    ) throws IOException {
        try {
            GetTokenResult result = Tasks.await(
                    user.getIdToken(forceRefresh),
                    15,
                    TimeUnit.SECONDS
            );

            String token = result.getToken();

            if (token == null || token.trim().isEmpty()) {
                throw new IOException(
                        "No se pudo obtener un token de autenticación."
                );
            }

            return token;

        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();

            throw new IOException(
                    "La consulta de autenticación fue interrumpida.",
                    error
            );

        } catch (TimeoutException error) {
            throw new IOException(
                    "Se agotó el tiempo para actualizar la autenticación.",
                    error
            );

        } catch (ExecutionException error) {
            Throwable cause = error.getCause();

            if (
                    cause instanceof FirebaseAuthInvalidUserException
                            || cause instanceof FirebaseAuthInvalidCredentialsException
            ) {
                closeSessionIfUnchanged(uid, sessionMarker);
            }

            throw new IOException(
                    "No se pudo actualizar la autenticación.",
                    cause != null ? cause : error
            );
        }
    }

    private void ensureSameSession(
            String uid,
            String sessionMarker
    ) throws IOException {
        FirebaseUser currentUser = auth.getCurrentUser();

        if (
                currentUser == null
                        || !uid.equals(currentUser.getUid())
                        || !uid.equals(storage.getFirebaseUid())
                        || !sessionMarker.equals(storage.getToken())
        ) {
            throw new IOException(
                    "La sesión cambió durante la consulta. Inténtalo nuevamente."
            );
        }
    }

    private void closeSessionIfUnchanged(
            String uid,
            String sessionMarker
    ) {
        mainHandler.post(() -> {
            // la respuesta antigua no debe cerrar una sesión nueva.
            if (
                    !uid.equals(storage.getFirebaseUid())
                            || !sessionMarker.equals(storage.getToken())
            ) {
                return;
            }

            FirebaseUser currentUser = auth.getCurrentUser();

            if (
                    currentUser != null
                            && !uid.equals(currentUser.getUid())
            ) {
                return;
            }

            SessionManager.cerrarSesion(TaskLinkApp.get());
        });
    }
}