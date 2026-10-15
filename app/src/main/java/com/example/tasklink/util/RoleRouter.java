package com.example.tasklink.util;

import android.content.Context;
import android.content.Intent;

import androidx.annotation.Nullable;

import com.example.tasklink.ui.admin.AdminDashboardActivity;
import com.example.tasklink.ui.guardian.GuardianHomeActivity;
import com.example.tasklink.ui.student.StudentDashboardActivity;
import com.example.tasklink.ui.teacher.TeacherHomeActivity;

import java.util.Locale;

public final class RoleRouter {
    private RoleRouter() { }

    @Nullable
    public static Intent intentFor(Context ctx, @Nullable String rol) {
        if (rol == null) return null;
        switch (rol.toUpperCase(Locale.ROOT)) {
            case Constants.ROL_ESTUDIANTE: return new Intent(ctx, StudentDashboardActivity.class);
            case Constants.ROL_DOCENTE:    return new Intent(ctx, TeacherHomeActivity.class);
            case Constants.ROL_TUTOR:      return new Intent(ctx, GuardianHomeActivity.class);
            case Constants.ROL_ADMIN:      return new Intent(ctx, AdminDashboardActivity.class);
            default:                       return null;
        }
    }
}