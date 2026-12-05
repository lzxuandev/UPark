package com.assignment.upark.map.network;

import java.util.List;

public class RoutesModels {

    // ---------- What we send ----------
    public static class Request {
        public Waypoint origin;
        public Waypoint destination;
        public String travelMode;          // "DRIVE" or "WALK"
        public String routingPreference;   // only for DRIVE, null is skipped by Gson

        public Request(double oLat, double oLng, double dLat, double dLng, String mode) {
            origin = new Waypoint(oLat, oLng);
            destination = new Waypoint(dLat, dLng);
            travelMode = mode;
            if (mode.equals("DRIVE")) routingPreference = "TRAFFIC_AWARE";
        }
    }

    public static class Waypoint {
        public Location location;
        public Waypoint(double lat, double lng) {
            location = new Location();
            location.latLng = new Coord();
            location.latLng.latitude = lat;
            location.latLng.longitude = lng;
        }
    }

    public static class Location { public Coord latLng; }

    public static class Coord {
        public double latitude;
        public double longitude;
    }

    // ---------- What we get back ----------
    public static class Response { public List<Route> routes; }

    public static class Route {
        public int distanceMeters;
        public String duration;        // looks like "312s"
        public Polyline polyline;
    }

    public static class Polyline { public String encodedPolyline; }
}