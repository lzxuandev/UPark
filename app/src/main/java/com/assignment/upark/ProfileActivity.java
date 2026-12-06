package com.assignment.upark;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.assignment.upark.models.User;
import com.assignment.upark.repositories.UserRepository;
import com.assignment.upark.utils.SessionManager;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private UserRepository repository;

    private LinearLayout guestContainer, authenticatedContainer;
    private ProgressBar progressBar;

    private TextView tvAvatar, tvProfileName, tvRole;
    private TextView tvVerificationStatus, tvSyncStatus;
    private TextView tvFullName, tvEmail, tvUtarId, tvPhone, tvPlateNumber;

    private MaterialButton btnEditProfile, btnLogout;

    private boolean sessionValidated = false;
    private boolean cachedProfileDisplayed = false;
    private int loadVersion = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_profile);

        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightNavigationBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.profileRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        sessionManager = new SessionManager(this);
        repository = new UserRepository(this);

        initializeViews();
        initializeListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfile();
    }

    @Override
    protected void onPause() {
        super.onPause();

        loadVersion++;
        sessionValidated = false;

        authenticatedContainer.setVisibility(View.GONE);
    }

    // Initialize UI components
    private void initializeViews() {
        guestContainer = findViewById(R.id.guestContainer);
        authenticatedContainer = findViewById(R.id.authenticatedContainer);
        progressBar = findViewById(R.id.progressBar);

        tvAvatar = findViewById(R.id.tvAvatar);
        tvProfileName = findViewById(R.id.tvProfileName);
        tvRole = findViewById(R.id.tvRole);
        tvVerificationStatus = findViewById(R.id.tvVerificationStatus);
        tvSyncStatus = findViewById(R.id.tvSyncStatus);

        tvFullName = findViewById(R.id.tvFullName);
        tvEmail = findViewById(R.id.tvEmail);
        tvUtarId = findViewById(R.id.tvUtarId);
        tvPhone = findViewById(R.id.tvPhone);
        tvPlateNumber = findViewById(R.id.tvPlateNumber);

        btnEditProfile = findViewById(R.id.btnEditProfile);
        btnLogout = findViewById(R.id.btnLogout);

        setAccountActionsEnabled(false);
    }

    // Initialize click listeners
    private void initializeListeners() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnGuestLogin).setOnClickListener(v ->
                startActivity(new Intent(this, LoginActivity.class)));

        findViewById(R.id.btnGuestRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        btnEditProfile.setOnClickListener(v -> {
            if (!sessionValidated || !sessionManager.isLoggedIn()) return;

            startActivity(new Intent(this, EditProfileActivity.class));
        });

        btnLogout.setOnClickListener(v -> {
            if (!sessionManager.isLoggedIn()) return;

            showLogoutDialog();
        });
    }

    // Enable or disable account modification actions
    private void setAccountActionsEnabled(boolean enabled) {
        btnEditProfile.setEnabled(enabled);
        btnLogout.setEnabled(sessionManager.isLoggedIn());
    }
    // Check whether an asynchronous request is still valid
    private boolean isCurrentRequest(int version, String uid) {
        return version == loadVersion
                && uid != null
                && uid.equals(sessionManager.getCurrentUid());
    }

    // Load cached profile before synchronizing with Firebase
    private void loadProfile() {
        int version = ++loadVersion;

        sessionValidated = false;
        cachedProfileDisplayed = false;

        guestContainer.setVisibility(View.GONE);
        authenticatedContainer.setVisibility(View.GONE);

        clearProfileViews();
        setAccountActionsEnabled(false);

        if (!sessionManager.isLoggedIn()) {
            showGuestMode();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        String uid = sessionManager.getCurrentUid();

        repository.getCachedUser()
                .addOnCompleteListener(this, task -> {
                    if (!isCurrentRequest(version, uid)) return;

                    if (task.isSuccessful()) {
                        User cachedUser = task.getResult();

                        if (cachedUser != null
                                && uid.equals(cachedUser.getUid())
                                && User.ROLE_STUDENT.equals(cachedUser.getRole())
                                && sessionManager.isEmailVerified()) {

                            displayUserProfile(cachedUser);
                            showCachedMode();
                        }
                    }

                    synchronizeProfile(version, uid);
                });
    }

    // Display locally cached information
    private void showCachedMode() {
        cachedProfileDisplayed = true;
        sessionValidated = false;

        guestContainer.setVisibility(View.GONE);
        authenticatedContainer.setVisibility(View.VISIBLE);
        progressBar.setVisibility(View.GONE);

        tvVerificationStatus.setVisibility(View.GONE);

        tvSyncStatus.setText("Syncing profile...");
        tvSyncStatus.setTextColor(getColor(R.color.text_secondary));
        tvSyncStatus.setVisibility(View.VISIBLE);

        tvPlateNumber.setText("Loading...");

        setAccountActionsEnabled(false);
    }

    // Validate session and retrieve the latest profile
    private void synchronizeProfile(int version, String uid) {
        sessionManager.validateSession()
                .addOnSuccessListener(this, user -> {
                    if (!isCurrentRequest(version, uid)) return;

                    displayUserProfile(user);
                    showAuthenticatedMode();

                    loadVehicle(version, uid);
                })
                .addOnFailureListener(this, e -> {
                    if (version != loadVersion) return;

                    progressBar.setVisibility(View.GONE);

                    if (!sessionManager.isLoggedIn()) {
                        logoutUser();
                        return;
                    }

                    if (!isCurrentRequest(version, uid)) {
                        loadProfile();
                        return;
                    }

                    if (cachedProfileDisplayed
                            && sessionManager.isEmailVerified()
                            && isNetworkError(e)) {

                        showOfflineMode();

                    } else {
                        sessionValidated = false;
                        cachedProfileDisplayed = false;

                        authenticatedContainer.setVisibility(View.GONE);

                        clearProfileViews();
                        setAccountActionsEnabled(false);

                        showSessionError();
                    }
                });
    }

    // Detect temporary network-related errors
    private boolean isNetworkError(Throwable error) {
        Throwable cause = error;

        while (cause != null) {
            if (cause instanceof FirebaseNetworkException) {
                return true;
            }

            if (cause instanceof FirebaseFirestoreException) {
                FirebaseFirestoreException.Code code =
                        ((FirebaseFirestoreException) cause).getCode();

                if (code == FirebaseFirestoreException.Code.UNAVAILABLE
                        || code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED) {
                    return true;
                }
            }

            cause = cause.getCause();
        }

        return false;
    }

    // Display cached profile when the network is unavailable
    private void showOfflineMode() {
        sessionValidated = false;

        progressBar.setVisibility(View.GONE);
        guestContainer.setVisibility(View.GONE);
        authenticatedContainer.setVisibility(View.VISIBLE);

        tvVerificationStatus.setVisibility(View.GONE);

        tvSyncStatus.setText("Offline · Cached data");
        tvSyncStatus.setTextColor(getColor(R.color.orange));
        tvSyncStatus.setVisibility(View.VISIBLE);

        tvPlateNumber.setText("Unavailable offline");

        setAccountActionsEnabled(false);
    }

    // Display guest mode
    private void showGuestMode() {
        sessionValidated = false;
        cachedProfileDisplayed = false;

        clearProfileViews();

        progressBar.setVisibility(View.GONE);
        authenticatedContainer.setVisibility(View.GONE);
        guestContainer.setVisibility(View.VISIBLE);

        setAccountActionsEnabled(false);
    }

    // Display server-validated user profile
    private void showAuthenticatedMode() {
        sessionValidated = true;

        progressBar.setVisibility(View.GONE);
        guestContainer.setVisibility(View.GONE);
        authenticatedContainer.setVisibility(View.VISIBLE);

        tvVerificationStatus.setVisibility(View.VISIBLE);
        tvSyncStatus.setVisibility(View.GONE);

        setAccountActionsEnabled(true);
    }

    // Display personal information
    private void displayUserProfile(User user) {
        tvAvatar.setText(generateInitials(user.getFullName()));
        tvProfileName.setText(user.getFullName());
        tvRole.setText("UTAR Student");

        tvFullName.setText(user.getFullName());
        tvEmail.setText(user.getEmail());
        tvUtarId.setText(user.getUtarId());
        tvPhone.setText(user.getPhone());
    }

    // Retrieve vehicle without blocking the profile UI
    private void loadVehicle(int version, String uid) {
        tvPlateNumber.setText("Loading...");

        repository.getVehicle()
                .addOnSuccessListener(this, vehicle -> {
                    if (!isCurrentRequest(version, uid)) return;

                    if (vehicle == null) {
                        tvPlateNumber.setText("No vehicle registered");
                    } else {
                        tvPlateNumber.setText(vehicle.getPlateNumber());
                    }
                })
                .addOnFailureListener(this, e -> {
                    if (!isCurrentRequest(version, uid)) return;

                    tvPlateNumber.setText("Unable to load vehicle");
                });
    }

    // Generate avatar initials from full name
    private String generateInitials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "U";

        String[] words = fullName.trim().split("\\s+");
        String initials = words[0].substring(0, 1);

        if (words.length > 1) {
            initials += words[words.length - 1].substring(0, 1);
        }

        return initials.toUpperCase(Locale.ROOT);
    }

    // Handle session validation failure
    private void showSessionError() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Unable to Verify Session")
                .setMessage("Your account session could not be verified. Please check your connection or sign in again.")
                .setCancelable(false)
                .setNeutralButton("Back", (dialog, which) -> finish())
                .setNegativeButton("Retry", (dialog, which) -> loadProfile())
                .setPositiveButton("Sign In Again", (dialog, which) -> logoutUser())
                .show();
    }

    // Show logout confirmation dialog
    private void showLogoutDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to log out of your UPark account?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Logout", (dialog, which) -> logoutUser())
                .show();
    }

    // Sign out and clear local user data
    private void logoutUser() {
        int version = ++loadVersion;

        sessionValidated = false;
        cachedProfileDisplayed = false;

        guestContainer.setVisibility(View.GONE);
        authenticatedContainer.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);

        clearProfileViews();
        setAccountActionsEnabled(false);
        btnLogout.setEnabled(false);

        sessionManager.logout().addOnCompleteListener(this, task -> {
            if (version != loadVersion) return;

            showGuestMode();

            if (!task.isSuccessful()) {
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Cache Error")
                        .setMessage("You have been logged out, but local user data could not be cleared.")
                        .setPositiveButton("OK", null)
                        .show();
            }
        });
    }

    // Clear previously displayed user information
    private void clearProfileViews() {
        tvAvatar.setText("--");
        tvProfileName.setText("--");
        tvRole.setText("--");

        tvFullName.setText("--");
        tvEmail.setText("--");
        tvUtarId.setText("--");
        tvPhone.setText("--");
        tvPlateNumber.setText("--");

        tvVerificationStatus.setVisibility(View.GONE);
        tvSyncStatus.setVisibility(View.GONE);
    }
}