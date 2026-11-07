package com.example.tasklink.util;

import android.content.Context;
import android.content.Intent;

import androidx.annotation.Nullable;

import com.example.tasklink.MainActivity;

public final class RoleRouter {

    private RoleRouter() {
    }

    @Nullable
    public static Intent intentFor(
            Context context,
            @Nullable String role
    ) {
        AppRole recognizedRole = AppRole.fromValue(role);

        if (recognizedRole == null) {
            return null;
        }

        return new Intent(context, MainActivity.class);
    }
}