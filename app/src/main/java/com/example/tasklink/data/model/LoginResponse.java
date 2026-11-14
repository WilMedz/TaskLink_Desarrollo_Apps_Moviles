package com.example.tasklink.data.model;

public class LoginResponse {
    public String token;
    public String rol;
    public long usuarioId;
    public String nombres;
    public String apellidos;
    public String codigoEstudiante;
    public long seccionId;

    public String firebaseUid;

    public String getNombreCompleto() {
        String n = nombres == null ? "" : nombres;
        String a = apellidos == null ? "" : apellidos;
        return (n + " " + a).trim();
    }
}