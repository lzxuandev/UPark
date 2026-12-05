package com.assignment.upark.map.network;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RoutesClient {
    private static RoutesApi api;

    public static RoutesApi get() {
        if (api == null) {
            api = new Retrofit.Builder()
                    .baseUrl("https://routes.googleapis.com/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(RoutesApi.class);
        }
        return api;
    }
}