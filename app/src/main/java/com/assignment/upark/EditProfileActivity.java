
package com.assignment.upark;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.assignment.upark.models.User;
import com.assignment.upark.repositories.UserRepository;
import com.assignment.upark.utils.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import com.assignment.upark.utils.ValidationUtils;
import androidx.activity.OnBackPressedCallback;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import android.content.res.ColorStateList;
import androidx.core.content.ContextCompat;

public class EditProfileActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private UserRepository repository;

    private LinearLayout editProfileContainer;
    private ProgressBar progressBar;

    private TextInputEditText etFullName, etEmail, etUtarId;
    private TextInputEditText etPhone, etPlateNumber;

    private boolean isSendingResetEmail = false;
    private TextInputLayout fullNameLayout, phoneLayout, plateNumberLayout;

    private MaterialButton btnSaveChanges, btnChangePassword;

    private boolean sessionValidated = false;
    private boolean isLoading = false;

    private String currentUid;

    private String originalFullName = "";
    private String originalPhone = "";
    private String originalPlateNumber = "";
    private boolean isSaving = false;

    private int loadVersion = 0;

    // Retrieve trimmed input text
    private String getText(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    // Display successful profile update
    private void showSaveSuccess() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Profile Updated")
                .setMessage("Your profile information has been updated successfully.")
                .setCancelable(false)
                .setPositiveButton("OK", (dialog, which) -> finish())
                .show();
    }

    // Display profile update failure
    private void showSaveError() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Unable to Save Changes")
                .setMessage("Your changes could not be confirmed. Please check your connection and try again.")
                .setPositiveButton("OK", null)
                .show();
    }

    // Clear previous validation errors
    private void clearErrors() {
        fullNameLayout.setError(null);
        phoneLayout.setError(null);
        plateNumberLayout.setError(null);
    }
    // Control saving state and prevent duplicate submissions
    private void setSaving(boolean saving) {
        isSaving = saving;

        progressBar.setVisibility(saving ? View.VISIBLE : View.GONE);

        btnSaveChanges.setText(saving ? "Saving Changes..." : "Save Changes");

        findViewById(R.id.btnBack).setEnabled(!saving);

        setFormEnabled(!saving && sessionValidated);
    }


    // Enable or disable editable fields
    private void setFormEnabled(boolean enabled) {
        boolean canEdit = enabled && sessionValidated
                && !isSaving && !isLoading && !isSendingResetEmail;

        etFullName.setEnabled(canEdit);
        etPhone.setEnabled(canEdit);
        etPlateNumber.setEnabled(canEdit);

        btnSaveChanges.setEnabled(canEdit);
        btnChangePassword.setEnabled(canEdit);
    }

    // Confirm password reset request
    private void showChangePasswordDialog() {
        if (isLoading || isSaving || isSendingResetEmail || !sessionValidated) return;

        FirebaseUser user = sessionManager.getCurrentUser();

        if (user == null
                || !user.getUid().equals(currentUid)
                || !user.isEmailVerified()
                || user.getEmail() == null) {
            showAccessDenied();
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Change Password")
                .setMessage("A password reset link will be sent to:\n\n"
                        + user.getEmail()
                        + "\n\nDo you want to continue?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Send Email", (dialog, which) -> sendPasswordResetEmail())
                .show();
    }


    // Send password reset email to the authenticated user
    private void sendPasswordResetEmail() {
        if (isLoading || isSaving || isSendingResetEmail || !sessionValidated) return;

        int version = loadVersion;
        String uid = currentUid;

        if (uid == null || !uid.equals(sessionManager.getCurrentUid())) {
            showAccessDenied();
            return;
        }

        setSendingResetEmail(true);

        // Revalidate session before sending password reset email
        sessionManager.validateSession()
                .addOnSuccessListener(this, profile -> {
                    if (!isCurrentRequest(version, uid)) return;

                    FirebaseUser user = sessionManager.getCurrentUser();

                    if (user == null
                            || !uid.equals(user.getUid())
                            || !user.isEmailVerified()
                            || user.getEmail() == null) {
                        setSendingResetEmail(false);
                        showAccessDenied();
                        return;
                    }

                    FirebaseAuth.getInstance()
                            .sendPasswordResetEmail(user.getEmail())
                            .addOnSuccessListener(this, unused -> {
                                if (!isCurrentRequest(version, uid)) return;

                                setSendingResetEmail(false);
                                showPasswordResetSuccess();
                            })
                            .addOnFailureListener(this, e -> {
                                if (!isCurrentRequest(version, uid)) return;

                                setSendingResetEmail(false);
                                showPasswordResetError();
                            });
                })
                .addOnFailureListener(this, e -> {
                    if (version != loadVersion) return;

                    sessionValidated = false;

                    setSendingResetEmail(false);
                    showLoadError();
                });
    }


    // Control password reset loading state
    private void setSendingResetEmail(boolean sending) {
        isSendingResetEmail = sending;

        progressBar.setVisibility(sending ? View.VISIBLE : View.GONE);

        btnChangePassword.setText(sending ? "Sending Email..." : "Change Password");

        findViewById(R.id.btnBack).setEnabled(!sending && !isSaving);

        setFormEnabled(!sending && sessionValidated);
    }

    // Refresh SQLite cache after successful Firestore commit
    private void synchronizeSavedProfile(int version, String uid) {
        repository.getUserProfile()
                .addOnSuccessListener(this, user -> {
                    if (!isCurrentRequest(version, uid)) return;

                    setSaving(false);
                    showSaveSuccess();
                })
                .addOnFailureListener(this, e -> {
                    if (!isCurrentRequest(version, uid)) return;

                    setSaving(false);

                    new MaterialAlertDialogBuilder(this)
                            .setTitle("Profile Saved")
                            .setMessage("Your changes were saved successfully, but local data could not be synchronized. Your profile will refresh when the connection is available.")
                            .setCancelable(false)
                            .setPositiveButton("OK", (dialog, which) -> finish())
                            .show();
                });
    }

    // Display successful password reset email request
    private void showPasswordResetSuccess() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Password Reset Email Sent")
                .setMessage("Please check your registered email inbox and follow the instructions to reset your password.")
                .setPositiveButton("OK", null)
                .show();
    }

    // Display password reset email failure
    private void showPasswordResetError() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Unable to Send Email")
                .setMessage("The password reset email could not be sent. Please try again later.")
                .setPositiveButton("OK", null)
                .show();
    }

    // Validate and save modified profile information
    private void saveChanges() {
        if (isLoading || isSaving || isSendingResetEmail || !sessionValidated) return;

        if (currentUid == null || !currentUid.equals(sessionManager.getCurrentUid())) {
            showAccessDenied();
            return;
        }

        String fullName = getText(etFullName);
        String phone = getText(etPhone);
        String plateNumber = ValidationUtils.normalizePlateNumber(getText(etPlateNumber));

        if (!validateInputs(fullName, phone, plateNumber)) return;

        boolean profileChanged = !fullName.equals(originalFullName)
                || !phone.equals(originalPhone);

        boolean vehicleChanged = !plateNumber.equals(ValidationUtils.normalizePlateNumber(originalPlateNumber));

        if (!profileChanged && !vehicleChanged) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("No Changes")
                    .setMessage("You have not made any changes to your profile.")
                    .setPositiveButton("OK", null)
                    .show();

            return;
        }

        int version = loadVersion;
        String uid = currentUid;

        setSaving(true);

        // Revalidate session before modifying server data
        sessionManager.validateSession()
                .addOnSuccessListener(this, user -> {
                    if (!isCurrentRequest(version, uid)) return;

                    repository.saveProfileChanges(
                                    uid,
                                    fullName,
                                    phone,
                                    plateNumber,
                                    profileChanged,
                                    vehicleChanged)
                            .addOnSuccessListener(this, unused -> {
                                if (!isCurrentRequest(version, uid)) return;

                                synchronizeSavedProfile(version, uid);
                            })
                            .addOnFailureListener(this, e -> {
                                if (!isCurrentRequest(version, uid)) return;

                                setSaving(false);
                                showSaveError();
                            });
                })
                .addOnFailureListener(this, e -> {
                    if (version != loadVersion) return;

                    sessionValidated = false;
                    setSaving(false);
                    showLoadError();
                });
    }
    private boolean validateInputs(String fullName, String phone, String plateNumber) {
        clearErrors();

        if (!ValidationUtils.isValidFullName(fullName)) {
            fullNameLayout.setError("Please enter your full name.");
            etFullName.requestFocus();
            return false;
        }

        if (fullName.length() > 100) {
            fullNameLayout.setError("Full name cannot exceed 100 characters.");
            etFullName.requestFocus();
            return false;
        }

        if (!ValidationUtils.isValidPhone(phone)) {
            phoneLayout.setError("Please enter a valid Malaysian phone number.");
            etPhone.requestFocus();
            return false;
        }

        if (!originalPlateNumber.isEmpty() && plateNumber.isEmpty()) {
            plateNumberLayout.setError("Your registered vehicle cannot be removed.");
            etPlateNumber.requestFocus();
            return false;
        }

        if (!plateNumber.isEmpty() && !plateNumber.matches("[A-Z0-9]{1,15}")) {
            plateNumberLayout.setError("Please enter a valid vehicle plate number.");
            etPlateNumber.requestFocus();
            return false;
        }

        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_edit_profile);

        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightNavigationBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.editProfileRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        sessionManager = new SessionManager(this);
        repository = new UserRepository(this);

        initializeViews();

        // Apply consistent input outline colors
        ColorStateList strokeColors = new ColorStateList(
                new int[][]{
                        new int[]{-android.R.attr.state_enabled},
                        new int[]{android.R.attr.state_focused},
                        new int[]{android.R.attr.state_hovered},
                        new int[]{}
                },
                new int[]{
                        ContextCompat.getColor(this, R.color.border),
                        ContextCompat.getColor(this, R.color.primary),
                        ContextCompat.getColor(this, R.color.text_secondary),
                        ContextCompat.getColor(this, R.color.text_secondary)
                }
        );

        fullNameLayout.setBoxStrokeColorStateList(strokeColors);
        phoneLayout.setBoxStrokeColorStateList(strokeColors);
        plateNumberLayout.setBoxStrokeColorStateList(strokeColors);


        initializeListeners();
    }

    @Override
    protected void onStart() {
        super.onStart();
        loadProfile();
    }

    @Override
    protected void onStop() {
        super.onStop();

        loadVersion++;
        sessionValidated = false;
        editProfileContainer.setVisibility(View.GONE);
    }

    // Initialize UI components
    private void initializeViews() {
        editProfileContainer = findViewById(R.id.editProfileContainer);
        progressBar = findViewById(R.id.progressBar);

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etUtarId = findViewById(R.id.etUtarId);
        etPhone = findViewById(R.id.etPhone);
        etPlateNumber = findViewById(R.id.etPlateNumber);

        fullNameLayout = findViewById(R.id.fullNameLayout);
        phoneLayout = findViewById(R.id.phoneLayout);
        plateNumberLayout = findViewById(R.id.plateNumberLayout);

        btnSaveChanges = findViewById(R.id.btnSaveChanges);
        btnChangePassword = findViewById(R.id.btnChangePassword);

        etEmail.setKeyListener(null);
        etUtarId.setKeyListener(null);

        editProfileContainer.setVisibility(View.GONE);

        setFormEnabled(false);
    }

    // Initialize click listeners
    private void initializeListeners() {
        findViewById(R.id.btnBack).setOnClickListener(v -> {
            if (!isSaving && !isSendingResetEmail) finish();
        });

        btnSaveChanges.setOnClickListener(v -> saveChanges());

        btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!isSaving && !isSendingResetEmail) finish();
            }
        });
    }
    // Validate the current session and load user information
    private void loadProfile() {
        int version = ++loadVersion;

        sessionValidated = false;

        setLoading(false);
        setSaving(false);
        setSendingResetEmail(false);

        editProfileContainer.setVisibility(View.GONE);

        setFormEnabled(false);
        clearForm();

        if (!sessionManager.isLoggedIn()) {
            showAccessDenied();
            return;
        }

        currentUid = sessionManager.getCurrentUid();
        String uid = currentUid;

        setLoading(true);

        sessionManager.validateSession()
                .addOnSuccessListener(this, user -> {
                    if (!isCurrentRequest(version, uid)) return;

                    populateUserInformation(user);
                    loadVehicle(version, uid);
                })
                .addOnFailureListener(this, e -> {
                    if (version != loadVersion) return;

                    setLoading(false);
                    showLoadError();
                });
    }

    // Populate personal information
    private void populateUserInformation(User user) {
        originalFullName = safeText(user.getFullName());
        originalPhone = safeText(user.getPhone());

        etFullName.setText(originalFullName);
        etEmail.setText(safeText(user.getEmail()));
        etUtarId.setText(safeText(user.getUtarId()));
        etPhone.setText(originalPhone);
    }

    // Load existing vehicle information
    private void loadVehicle(int version, String uid) {
        repository.getVehicle()
                .addOnSuccessListener(this, vehicle -> {
                    if (!isCurrentRequest(version, uid)) return;

                    originalPlateNumber = vehicle == null
                            ? ""
                            : safeText(vehicle.getPlateNumber());

                    etPlateNumber.setText(originalPlateNumber);

                    sessionValidated = true;

                    setLoading(false);
                    setFormEnabled(true);

                    editProfileContainer.setVisibility(View.VISIBLE);
                })
                .addOnFailureListener(this, e -> {
                    if (version != loadVersion) return;

                    setLoading(false);
                    showLoadError();
                });
    }

    // Check whether the request belongs to the current session
    private boolean isCurrentRequest(int version, String uid) {
        if (version != loadVersion) return false;

        if (uid == null || !uid.equals(sessionManager.getCurrentUid())) {
            sessionValidated = false;

            setLoading(false);
            setSaving(false);
            setSendingResetEmail(false);

            clearForm();
            showAccessDenied();

            return false;
        }

        return true;
    }

    private void setLoading(boolean loading) {
        isLoading = loading;

        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);

        if (loading) {
            setFormEnabled(false);
        }
    }

    // Clear existing form information
    private void clearForm() {
        etFullName.setText("");
        etEmail.setText("");
        etUtarId.setText("");
        etPhone.setText("");
        etPlateNumber.setText("");

        fullNameLayout.setError(null);
        phoneLayout.setError(null);
        plateNumberLayout.setError(null);

        originalFullName = "";
        originalPhone = "";
        originalPlateNumber = "";
    }

    // Convert nullable values into safe text
    private String safeText(String value) {
        return value == null ? "" : value;
    }

    // Handle unauthorized access
    private void showAccessDenied() {
        sessionValidated = false;

        setFormEnabled(false);
        editProfileContainer.setVisibility(View.GONE);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Access Denied")
                .setMessage("Please sign in with a verified UPark account to edit your profile.")
                .setCancelable(false)
                .setPositiveButton("OK", (dialog, which) -> finish())
                .show();
    }

    // Handle profile loading failure
    private void showLoadError() {
        sessionValidated = false;

        setFormEnabled(false);
        editProfileContainer.setVisibility(View.GONE);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Unable to Load Profile")
                .setMessage("Your profile could not be loaded. Please check your connection and try again.")
                .setCancelable(false)
                .setNegativeButton("Back", (dialog, which) -> finish())
                .setPositiveButton("Retry", (dialog, which) -> loadProfile())
                .show();
    }
}
