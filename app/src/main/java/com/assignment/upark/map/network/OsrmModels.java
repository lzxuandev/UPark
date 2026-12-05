package com.assignment.upark.map.network;

import java.util.List;

public class OsrmModels {
    public static class Response {
        public List<Route> routes;
    }

    public static class Route {
        public double distance;   // metres
        public double duration;   // seconds
        public String geometry;   // encoded polyline
    }
}