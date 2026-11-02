package com.example.tasklink.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;


import com.example.tasklink.databinding.ActivityLoginBinding;

import com.example.tasklink.TaskLinkApp;
import com.example.tasklink.util.Resource;
import com.example.tasklink.util.RoleRouter;
import com.example.tasklink.viewmodel.AuthViewModel;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private AuthViewModel authViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authViewModel = new ViewModelProvider(this)
                .get(AuthViewModel.class);

        authViewModel.getLogin().observe(this, resultado -> {
            if (resultado == null) return;

            boolean cargando = resultado.status == Resource.Status.LOADING;

            binding.progress.setVisibility(
                    cargando ? View.VISIBLE : View.GONE
            );
            binding.btnIngresar.setEnabled(!cargando);

            if (resultado.status == Resource.Status.ERROR) {
                binding.tilClave.setError(resultado.message);
                authViewModel.limpiar();
                return;
            }

            if (resultado.status == Resource.Status.SUCCESS
                    && resultado.data != null) {

                Intent destino = RoleRouter.intentFor(
                        this,
                        resultado.data.rol
                );

                if (destino == null) {
                    TaskLinkApp.get().storage().clear();
                    binding.tilClave.setError(
                            "Tu cuenta no tiene un rol reconocido."
                    );
                    authViewModel.limpiar();
                    return;
                }

                destino.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_CLEAR_TASK
                );

                startActivity(destino);
                finish();
            }
        });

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

        authViewModel.login(usuario, clave);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}