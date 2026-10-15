package com.example.tasklink;

import android.app.Application;

import com.example.tasklink.data.local.SecureStorage;
import com.example.tasklink.data.remote.ApiService;
import com.example.tasklink.data.remote.RetrofitClient;

public class TaskLinkApp extends Application {

    private static TaskLinkApp instance;
    private SecureStorage storage;
    private ApiService api;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        storage = new SecureStorage(this);
        api = RetrofitClient.create(storage);
    }

    public static TaskLinkApp get() { return instance; }

    public SecureStorage storage() { return storage; }

    public ApiService api() { return api; }
}