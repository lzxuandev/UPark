package com.assignment.upark.map.network;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Url;

public interface OsrmApi {
    @GET
    Call<OsrmModels.Response> route(@Url String url);
}