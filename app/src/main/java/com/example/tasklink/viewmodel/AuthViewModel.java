package com.example.tasklink.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.tasklink.data.model.LoginResponse;
import com.example.tasklink.data.repository.AuthRepository;
import com.example.tasklink.util.Resource;

public class AuthViewModel extends ViewModel {

    private final AuthRepository repo = new AuthRepository();
    private final MutableLiveData<Resource<LoginResponse>> login = new MutableLiveData<>();

    public LiveData<Resource<LoginResponse>> getLogin() { return login; }

    public void login(String usuario, String clave) {
        repo.login(usuario, clave, login);
    }

    public void limpiar() { login.setValue(null); }
}