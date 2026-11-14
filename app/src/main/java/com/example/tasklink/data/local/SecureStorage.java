package com.example.tasklink.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import com.example.tasklink.data.model.LoginResponse;

import java.io.IOException;
import java.security.GeneralSecurityException;

public class SecureStorage {

    private static final String FILE = "tasklink_secure";
    private static final String K_TOKEN = "jwt";
    private static final String K_ROL = "rol";
    private static final String K_NOMBRES = "nombres";
    private static final String K_USER_ID = "usuario_id";
    private static final String K_SECCION = "seccion_id";
    private static final String K_CODIGO = "codigo_estudiante";
    private static final String K_NOTIF = "notificaciones";
    private static final String K_FIREBASE_UID = "firebase_uid";

    private final SharedPreferences prefs;

    public SecureStorage(Context ctx) {
        try {
            MasterKey key = new MasterKey.Builder(ctx)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            prefs = EncryptedSharedPreferences.create(
                    ctx, FILE, key,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("No se pudo iniciar el almacenamiento cifrado", e);
        }
    }

    public void saveSession(LoginResponse r) {
        prefs.edit()
                .putString(K_TOKEN, r.token)
                .putString(K_ROL, r.rol)
                .putString(K_NOMBRES, r.getNombreCompleto())
                .putLong(K_USER_ID, r.usuarioId)
                .putLong(K_SECCION, r.seccionId)
                .putString(K_CODIGO, r.codigoEstudiante)
                .putString(K_FIREBASE_UID, r.firebaseUid)
                .apply();
    }

    public boolean isLoggedIn() { return getToken() != null; }

    public String getToken() { return prefs.getString(K_TOKEN, null); }

    public String getRol() { return prefs.getString(K_ROL, null); }

    public String getNombres() { return prefs.getString(K_NOMBRES, ""); }

    public long getUserId() { return prefs.getLong(K_USER_ID, 0L); }

    public long getSeccionId() { return prefs.getLong(K_SECCION, 0L); }

    public String getCodigoEstudiante() { return prefs.getString(K_CODIGO, null); }

    public boolean notificacionesActivas() { return prefs.getBoolean(K_NOTIF, true); }
    public String getFirebaseUid() {
        return prefs.getString(K_FIREBASE_UID, null);
    }

    public void setNotificaciones(boolean activas) {
        prefs.edit().putBoolean(K_NOTIF, activas).apply();
    }

    public void clear() {
        prefs.edit()
                .remove(K_TOKEN).remove(K_ROL).remove(K_NOMBRES)
                .remove(K_USER_ID).remove(K_SECCION).remove(K_CODIGO)
                .remove(K_FIREBASE_UID)
                .apply();
    }
}