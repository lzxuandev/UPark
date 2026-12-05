package com.assignment.upark.map.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.assignment.upark.map.network.OsrmClient;
import com.assignment.upark.map.network.OsrmModels;

import com.assignment.upark.BuildConfig;
import com.assignment.upark.R;
import com.assignment.upark.map.data.CampusData;
import com.assignment.upark.map.model.Destination;
import com.assignment.upark.map.network.RoutesClient;
import com.assignment.upark.map.network.RoutesModels;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.JointType;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MapStyleOptions;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.gms.maps.model.RoundCap;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.maps.android.PolyUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MapActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "UParkMap";
    private static final String FIELD_MASK =
            "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline";
    private static final LatLng UTAR_KAMPAR = new LatLng(4.3385, 101.1405);

    private GoogleMap map;
    private FusedLocationProviderClient fusedClient;
    private LatLng myLatLng;
    private Destination selected;
    private Polyline routeLine;
    private boolean routeActive = false;

    private final List<Destination> destinations = CampusData.getAll();

    private AutoCompleteTextView etSearch;
    private ChipGroup chipGroup;
    private LinearLayout topBar, panel;
    private TextView tvName, tvDetail, tvDistance;
    private Button btnNavigate;
    private Chip chipDrive, chipWalk;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        if (hasLocationPermission()) {
                            enableMyLocation();
                        } else {
                            Toast.makeText(this,
                                    "Location permission is needed to guide you",
                                    Toast.LENGTH_LONG).show();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        etSearch = findViewById(R.id.etSearch);
        chipGroup = findViewById(R.id.chipGroup);
        topBar = findViewById(R.id.topBar);
        panel = findViewById(R.id.panel);
        tvName = findViewById(R.id.tvName);
        tvDetail = findViewById(R.id.tvDetail);
        tvDistance = findViewById(R.id.tvDistance);
        btnNavigate = findViewById(R.id.btnNavigate);
        chipDrive = findViewById(R.id.chipDrive);
        chipWalk = findViewById(R.id.chipWalk);

        applyInsets();
        setupSearch();
        setupChips();
        setupModeChips();

        btnNavigate.setOnClickListener(v -> {
            if (selected == null) return;
            if (routeActive) {
                resetRouteUi();
                showStraightLine(selected);
            } else {
                startRoute();
            }
        });

        fusedClient = LocationServices.getFusedLocationProviderClient(this);

        SupportMapFragment mapFragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    private void applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            topBar.setPadding(dp(16), bars.top + dp(12), dp(16), 0);
            panel.setPadding(dp(20), dp(20), dp(20), dp(20) + bars.bottom);
            return insets;
        });
    }

    private void setupSearch() {
        List<String> names = new ArrayList<>();
        for (Destination d : destinations) names.add(d.name);

        etSearch.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, names));

        etSearch.setOnItemClickListener((parent, view, position, id) -> {
            String name = (String) parent.getItemAtPosition(position);
            for (Destination d : destinations) {
                if (d.name.equals(name)) {
                    selectDestination(d);
                    break;
                }
            }
            hideKeyboard();
        });
    }

    private void setupChips() {
        for (Destination d : destinations) {
            if (!d.quickPick) continue;
            Chip chip = new Chip(this);
            chip.setText(d.name);
            chip.setTextColor(getColor(R.color.upark_navy));
            chip.setChipBackgroundColor(ColorStateList.valueOf(getColor(R.color.upark_paper)));
            chip.setChipStrokeColor(ColorStateList.valueOf(getColor(R.color.upark_line)));
            chip.setChipStrokeWidth((float) dp(1));
            chip.setOnClickListener(v -> selectDestination(d));
            chipGroup.addView(chip);
        }
    }

    private void setupModeChips() {
        int[][] states = {{android.R.attr.state_checked}, {}};
        for (Chip chip : new Chip[]{chipDrive, chipWalk}) {
            chip.setChipBackgroundColor(new ColorStateList(states,
                    new int[]{getColor(R.color.upark_navy), getColor(R.color.upark_paper)}));
            chip.setTextColor(new ColorStateList(states,
                    new int[]{Color.WHITE, getColor(R.color.upark_navy)}));
            chip.setChipStrokeColor(ColorStateList.valueOf(getColor(R.color.upark_line)));
            chip.setChipStrokeWidth((float) dp(1));
            chip.setCheckedIconVisible(false);
            chip.setOnClickListener(v -> {
                if (routeActive && selected != null) startRoute();
            });
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        map = googleMap;
        map.setMapStyle(MapStyleOptions.loadRawResourceStyle(this, R.raw.map_style));
        map.setPadding(0, dp(140), 0, 0);
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(UTAR_KAMPAR, 16f));

        BitmapDescriptor pin = pinIcon(R.drawable.ic_pin);
        for (Destination d : destinations) {
            Marker m = map.addMarker(new MarkerOptions()
                    .position(d.toLatLng())
                    .title(d.name)
                    .icon(pin));
            if (m != null) m.setTag(d);
        }

        map.setOnMarkerClickListener(marker -> {
            Object tag = marker.getTag();
            if (tag instanceof Destination) selectDestination((Destination) tag);
            return true;
        });
        map.setOnMapClickListener(latLng -> hidePanel());

        if (hasLocationPermission()) {
            enableMyLocation();
        } else {
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    // ---------------------------------------------------------------- destination

    private void selectDestination(Destination d) {
        resetRouteUi();
        selected = d;
        etSearch.setText(d.name, false);

        if (map != null) {
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(d.toLatLng(), 17f));
        }

        tvName.setText(d.name);
        tvDetail.setText(d.detail);
        showStraightLine(d);
        showPanel();
    }

    private void showStraightLine(Destination d) {
        if (myLatLng == null) {
            tvDistance.setText("");
            return;
        }
        float[] r = new float[1];
        Location.distanceBetween(myLatLng.latitude, myLatLng.longitude, d.lat, d.lng, r);
        tvDistance.setText(formatDistance(Math.round(r[0])) + " away (straight line)");
    }

    // ---------------------------------------------------------------- routing

    @SuppressLint("MissingPermission")
    private void startRoute() {
        if (selected == null) return;

        if (!hasLocationPermission()) {
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
            return;
        }

        btnNavigate.setEnabled(false);
        btnNavigate.setText("Finding route...");

        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY,
                        new CancellationTokenSource().getToken())
                .addOnSuccessListener(loc -> {
                    if (loc == null) {
                        routeFailed("Can't get your location. Is GPS on?");
                        return;
                    }
                    myLatLng = new LatLng(loc.getLatitude(), loc.getLongitude());
                    requestRoute();
                })
                .addOnFailureListener(e -> routeFailed("Can't get your location."));
    }
    private void requestRoute() {
        final String mode = chipWalk.isChecked() ? "WALK" : "DRIVE";
        String profile = mode.equals("WALK") ? "routed-foot/route/v1/foot" : "routed-car/route/v1/driving";

        // OSRM uses longitude,latitude order
        String url = String.format(Locale.US,
                "https://routing.openstreetmap.de/%s/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=polyline",
                profile,
                myLatLng.longitude, myLatLng.latitude,
                selected.lng, selected.lat);

        OsrmClient.get().route(url).enqueue(new Callback<OsrmModels.Response>() {
            @Override
            public void onResponse(Call<OsrmModels.Response> call,
                                   Response<OsrmModels.Response> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    routeFailed("Route request failed (code " + response.code() + ")");
                    return;
                }
                List<OsrmModels.Route> routes = response.body().routes;
                if (routes == null || routes.isEmpty() || routes.get(0).geometry == null) {
                    routeFailed("No route found. Is your location near campus?");
                    return;
                }
                OsrmModels.Route r = routes.get(0);
                int meters = (int) Math.round(r.distance);
                // Walking time: estimate from distance at ~5 km/h so it is always realistic
                long seconds = mode.equals("WALK")
                        ? Math.round(r.distance / 1.4)
                        : Math.round(r.duration);
                showRoute(r.geometry, meters, seconds, mode);
            }

            @Override
            public void onFailure(Call<OsrmModels.Response> call, Throwable t) {
                Log.e(TAG, "Route call failed", t);
                routeFailed("No internet connection?");
            }
        });
    }

    private void showRoute(String encoded, int meters, long seconds, String mode) {
        List<LatLng> points = PolyUtil.decode(encoded);

        if (routeLine != null) routeLine.remove();
        routeLine = map.addPolyline(new PolylineOptions()
                .addAll(points)
                .color(getColor(R.color.upark_red))
                .width(dp(6))
                .startCap(new RoundCap())
                .endCap(new RoundCap())
                .jointType(JointType.ROUND));

        LatLngBounds.Builder bounds = new LatLngBounds.Builder();
        for (LatLng p : points) bounds.include(p);
        map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), dp(90)));

        tvDistance.setText(formatDistance(meters) + "  •  "
                + formatDuration(seconds) + "  •  "
                + (mode.equals("WALK") ? "Walking" : "Driving"));

        routeActive = true;
        btnNavigate.setEnabled(true);
        btnNavigate.setText("End route");
    }

    private void routeFailed(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        btnNavigate.setEnabled(true);
        btnNavigate.setText(routeActive ? "End route" : "Start navigation");
    }

    private void resetRouteUi() {
        if (routeLine != null) {
            routeLine.remove();
            routeLine = null;
        }
        routeActive = false;
        btnNavigate.setEnabled(true);
        btnNavigate.setText("Start navigation");
    }

    private void logError(Response<?> response) {
        try {
            if (response.errorBody() != null) {
                Log.e(TAG, "Routes error " + response.code() + ": " + response.errorBody().string());
            }
        } catch (IOException e) {
            Log.e(TAG, "Could not read error body", e);
        }
    }
    private String readError(Response<?> response) {
        try {
            if (response.errorBody() != null) return response.errorBody().string();
        } catch (IOException e) {
            return "Could not read error body";
        }
        return "No error message returned";
    }
    // ---------------------------------------------------------------- helpers

    private String formatDistance(int meters) {
        if (meters < 1000) return (Math.round(meters / 10f) * 10) + " m";
        return String.format(Locale.getDefault(), "%.1f km", meters / 1000f);
    }

    private String formatDuration(long seconds) {
        long min = Math.max(1, Math.round(seconds / 60.0));
        if (min < 60) return min + " min";
        return (min / 60) + " h " + (min % 60) + " min";
    }

    private void showPanel() {
        if (panel.getVisibility() != View.VISIBLE) {
            panel.setVisibility(View.VISIBLE);
            panel.setTranslationY(dp(300));
            panel.animate().translationY(0).setDuration(250).start();
        }
    }

    private void hidePanel() {
        selected = null;
        resetRouteUi();
        panel.setVisibility(View.GONE);
    }

    private BitmapDescriptor pinIcon(int drawableRes) {
        Drawable d = ContextCompat.getDrawable(this, drawableRes);
        int w = dp(36);
        int h = dp(44);
        d.setBounds(0, 0, w, h);
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        d.draw(new Canvas(bitmap));
        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
        etSearch.clearFocus();
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private void enableMyLocation() {
        if (!hasLocationPermission()) return;

        map.setMyLocationEnabled(true);
        map.getUiSettings().setMyLocationButtonEnabled(true);

        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY,
                        new CancellationTokenSource().getToken())
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        myLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                        if (selected == null) {
                            map.animateCamera(CameraUpdateFactory.newLatLngZoom(myLatLng, 17f));
                        }
                    } else {
                        Toast.makeText(this, "Can't get your location yet. Is GPS on?",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}