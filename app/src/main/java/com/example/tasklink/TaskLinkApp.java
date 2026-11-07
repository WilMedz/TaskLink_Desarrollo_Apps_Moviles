package com.example.tasklink;

import android.app.Application;

import com.example.tasklink.data.TareaApiService;
import com.example.tasklink.data.local.SecureStorage;
import com.example.tasklink.data.remote.ApiService;
import com.example.tasklink.data.remote.RetrofitClient;

import retrofit2.Retrofit;

public class TaskLinkApp extends Application {

    private static TaskLinkApp instance;

    private SecureStorage storage;
    private ApiService api;
    private TareaApiService tareasApi;

    @Override
    public void onCreate() {
        super.onCreate();

        instance = this;
        storage = new SecureStorage(this);

        Retrofit retrofit = RetrofitClient.build(storage);

        api = retrofit.create(ApiService.class);
        tareasApi = retrofit.create(TareaApiService.class);
    }

    public static TaskLinkApp get() {
        return instance;
    }

    public SecureStorage storage() {
        return storage;
    }

    public ApiService api() {
        return api;
    }

    public TareaApiService tareasApi() {
        return tareasApi;
    }
}