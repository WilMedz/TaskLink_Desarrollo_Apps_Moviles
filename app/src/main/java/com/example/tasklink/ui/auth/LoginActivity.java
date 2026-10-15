package com.example.tasklink.ui.auth; // Actualiza el paquete según tu estructura de carpetas

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;

import com.example.tasklink.databinding.ActivityLoginBinding;
// Importa tu MainActivity u otras pantallas si es necesario:
// import com.example.tasklink.MainActivity;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnIngresar.setOnClickListener(v -> validarYIngresar());
    }

    private void validarYIngresar() {
        String usuario = binding.etUsuario.getText().toString().trim();
        String clave = binding.etClave.getText().toString();

        binding.tilUsuario.setError(null);
        binding.tilClave.setError(null);

        if (usuario.isEmpty()) {
            binding.tilUsuario.setError("Ingresa tu usuario");
            return;
        }
        if (clave.isEmpty()) {
            binding.tilClave.setError("Ingresa tu contraseña");
            return;
        }

        binding.progress.setVisibility(View.VISIBLE);
        // Aquí luego se llamará al AuthRepository (Retrofit)
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}