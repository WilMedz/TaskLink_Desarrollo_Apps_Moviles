package com.example.tasklink.data.remote;

import com.example.tasklink.data.model.LoginRequest;
import com.example.tasklink.data.model.LoginResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface ApiService {

    @POST("auth/login")
    Call<LoginResponse> login(@Body LoginRequest body);
}