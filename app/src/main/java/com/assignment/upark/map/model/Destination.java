package com.assignment.upark.map.model;

import com.google.android.gms.maps.model.LatLng;

public class Destination {
    public final String name;
    public final String detail;
    public final String category;
    public final double lat;
    public final double lng;
    public final boolean quickPick;

    public Destination(String name, String detail, String category,
                       double lat, double lng, boolean quickPick) {
        this.name = name;
        this.detail = detail;
        this.category = category;
        this.lat = lat;
        this.lng = lng;
        this.quickPick = quickPick;
    }

    public LatLng toLatLng() {
        return new LatLng(lat, lng);
    }
}