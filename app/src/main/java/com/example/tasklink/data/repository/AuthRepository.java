package com.example.tasklink.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.MutableLiveData;

import com.example.tasklink.TaskLinkApp;
import com.example.tasklink.data.local.SecureStorage;
import com.example.tasklink.data.model.LoginRequest;
import com.example.tasklink.data.model.LoginResponse;
import com.example.tasklink.data.remote.ApiService;
import com.example.tasklink.data.remote.LiveDataCallback;
import com.example.tasklink.util.Resource;

import retrofit2.Call;
import retrofit2.Response;

public class AuthRepository {

    private final ApiService api = TaskLinkApp.get().api();
    private final SecureStorage storage = TaskLinkApp.get().storage();

    public void login(String usuario, String clave,
                      MutableLiveData<Resource<LoginResponse>> out) {
        out.setValue(Resource.loading());
        api.login(new LoginRequest(usuario, clave))
                .enqueue(new LiveDataCallback<LoginResponse>(out) {
                    @Override
                    public void onResponse(@NonNull Call<LoginResponse> call,
                                           @NonNull Response<LoginResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            storage.saveSession(response.body());
                            out.postValue(Resource.success(response.body()));
                        } else if (response.code() == 401) {
                            out.postValue(Resource.error("Usuario o contraseña incorrectos."));
                        } else {
                            super.onResponse(call, response);
                        }
                    }
                });
    }
}