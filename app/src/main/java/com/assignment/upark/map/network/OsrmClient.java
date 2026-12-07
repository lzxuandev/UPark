package com.assignment.upark.map.network;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class OsrmClient {
    private static OsrmApi api;

    public static OsrmApi get() {
        if (api == null) {
            api = new Retrofit.Builder()
                    .baseUrl("https://routing.openstreetmap.de/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(OsrmApi.class);
        }
        return api;
    }
}