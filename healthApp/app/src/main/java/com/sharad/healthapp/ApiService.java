package com.sharad.healthapp;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface ApiService {

    @POST("/predict")
    Call<PredictResponse> predict(@Body Map<String, Object> body);
}
