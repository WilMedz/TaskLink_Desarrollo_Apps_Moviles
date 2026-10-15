package com.example.tasklink.data.remote;

import androidx.annotation.NonNull;

import com.example.tasklink.TaskLinkApp;
import com.example.tasklink.data.local.SecureStorage;
import com.example.tasklink.util.SessionManager;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class AuthInterceptor implements Interceptor {

    private final SecureStorage storage;

    public AuthInterceptor(SecureStorage storage) {
        this.storage = storage;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        String token = storage.getToken();

        Request.Builder builder = original.newBuilder();
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        Response response = chain.proceed(builder.build());

        boolean esLogin = original.url().encodedPath().endsWith("auth/login");
        if (response.code() == 401 && !esLogin && token != null) {
            SessionManager.cerrarSesion(TaskLinkApp.get());
        }
        return response;
    }
}