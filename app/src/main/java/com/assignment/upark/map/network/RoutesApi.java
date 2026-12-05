package com.assignment.upark.map.network;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface RoutesApi {
    @POST("directions/v2:computeRoutes")
    Call<RoutesModels.Response> computeRoutes(
            @Header("X-Goog-Api-Key") String apiKey,
            @Header("X-Goog-FieldMask") String fieldMask,
            @Body RoutesModels.Request body);
}