package com.example.tasklink.data.remote;

import androidx.annotation.NonNull;
import androidx.lifecycle.MutableLiveData;

import com.example.tasklink.util.Resource;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LiveDataCallback<T> implements Callback<T> {

    private final MutableLiveData<Resource<T>> destino;

    public LiveDataCallback(MutableLiveData<Resource<T>> destino) {
        this.destino = destino;
    }

    @Override
    public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
        if (response.isSuccessful()) {
            destino.postValue(Resource.success(response.body()));
        } else {
            destino.postValue(Resource.error(mensajePorCodigo(response.code())));
        }
    }

    @Override
    public void onFailure(@NonNull Call<T> call, @NonNull Throwable t) {
        destino.postValue(Resource.error(
                "Sin conexión con el servidor. Revisa tu internet e inténtalo de nuevo."));
    }

    public static String mensajePorCodigo(int code) {
        if (code == 400) return "Datos inválidos. Revisa la información ingresada.";
        if (code == 401) return "Tu sesión no es válida. Inicia sesión nuevamente.";
        if (code == 403) return "No tienes permiso para realizar esta acción.";
        if (code == 404) return "No se encontró la información solicitada.";
        if (code == 409) return "Ya existe un registro con esos datos.";
        if (code >= 500) return "El servidor tuvo un problema. Inténtalo más tarde.";
        return "Error inesperado (código " + code + ").";
    }
}