package com.example.tasklink.util;

import android.content.Context;
import android.content.Intent;

import com.example.tasklink.TaskLinkApp;
import com.example.tasklink.ui.auth.LoginActivity;

public final class SessionManager {
    private SessionManager() { }

    public static void cerrarSesion(Context ctx) {
        TaskLinkApp.get().storage().clear();
        Context app = ctx.getApplicationContext();
        Intent i = new Intent(app, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        app.startActivity(i);
    }
}