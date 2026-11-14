package com.example.tasklink.util;

import android.content.Context;
import android.content.Intent;

import com.example.tasklink.TaskLinkApp;
import com.example.tasklink.ui.auth.LoginActivity;
import com.google.firebase.auth.FirebaseAuth;

public final class SessionManager {

    private SessionManager() {
    }

    public static void cerrarSesion(Context context) {
        FirebaseAuth.getInstance().signOut();
        TaskLinkApp.get().storage().clear();

        Context app = context.getApplicationContext();

        Intent intent = new Intent(app, LoginActivity.class);
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        app.startActivity(intent);
    }
}