package com.example.tasklink.util;

public final class Constants {
    private Constants() { }

    //para las pruebas
    // Emulador: http://10.0.2.2:8080/api/
    // Celular físico: http://IP_DE_TU_PC:8080/api/
    // Producción: https://tu-dominio/api/   (debe terminar en "/")
    public static final String BASE_URL =
            "http://localhost:8080/api/";
    public static final String ROL_ESTUDIANTE = "ESTUDIANTE";
    public static final String ROL_DOCENTE = "DOCENTE";
    public static final String ROL_TUTOR = "TUTOR";
    public static final String ROL_ADMIN = "ADMIN";
}