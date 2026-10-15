package com.example.tasklink.data.model;

public class LoginRequest {
    public String usuario;
    public String clave;

    public LoginRequest(String usuario, String clave) {
        this.usuario = usuario;
        this.clave = clave;
    }
}
