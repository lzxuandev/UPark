package com.assignment.upark;

import android.os.Bundle;
import android.content.res.ColorStateList;
import androidx.core.content.ContextCompat;
import android.view.View;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.assignment.upark.models.User;
import com.assignment.upark.repositories.UserRepository;
import com.assignment.upark.utils.ValidationUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;

public class RegisterActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private UserRepository repository;

    private TextInputEditText etFullName, etEmail, etUtarId, etPhone;
    private TextInputEditText etPlateNumber, etPassword, etConfirmPassword;

    private TextInputLayout fullNameLayout, emailLayout, utarIdLayout;
    private TextInputLayout phoneLayout, plateNumberLayout;
    private TextInputLayout passwordLayout, confirmPasswordLayout;

    private MaterialButton btnRegister;
    private ProgressBar progressBar;

    private boolean isRegistering = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_register);

        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightNavigationBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.registerRoot), (v, insets) -> {
            Insets padding = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(padding.left, padding.top, padding.right, padding.bottom);
            return insets;
        });

        auth = FirebaseAuth.getInstance();
        repository = new UserRepository(this);

        initializeViews();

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
        emailLayout.setBoxStrokeColorStateList(strokeColors);
        utarIdLayout.setBoxStrokeColorStateList(strokeColors);
        phoneLayout.setBoxStrokeColorStateList(strokeColors);
        plateNumberLayout.setBoxStrokeColorStateList(strokeColors);
        passwordLayout.setBoxStrokeColorStateList(strokeColors);
        confirmPasswordLayout.setBoxStrokeColorStateList(strokeColors);


        findViewById(R.id.tvBack).setOnClickListener(v -> finish());
        findViewById(R.id.tvLogin).setOnClickListener(v -> finish());

        btnRegister.setOnClickListener(v -> registerUser());

        getOnBackPressedDispatcher().addCallback(this,
                new androidx.activity.OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (!isRegistering) finish();
                    }
                });
    }

    // Initialize UI components
    private void initializeViews() {
        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etUtarId = findViewById(R.id.etUtarId);
        etPhone = findViewById(R.id.etPhone);
        etPlateNumber = findViewById(R.id.etPlateNumber);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        fullNameLayout = findViewById(R.id.fullNameLayout);
        emailLayout = findViewById(R.id.emailLayout);
        utarIdLayout = findViewById(R.id.utarIdLayout);
        phoneLayout = findViewById(R.id.phoneLayout);
        plateNumberLayout = findViewById(R.id.plateNumberLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        confirmPasswordLayout = findViewById(R.id.confirmPasswordLayout);

        btnRegister = findViewById(R.id.btnRegister);
        progressBar = findViewById(R.id.progressBar);
    }

    // Retrieve input text
    private String getText(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString();
    }

    // Clear previous validation errors
    private void clearErrors() {
        fullNameLayout.setError(null);
        emailLayout.setError(null);
        utarIdLayout.setError(null);
        phoneLayout.setError(null);
        plateNumberLayout.setError(null);
        passwordLayout.setError(null);
        confirmPasswordLayout.setError(null);
    }

    // Display validation error
    private boolean showFieldError(TextInputLayout layout, TextInputEditText input, String message) {
        layout.setError(message);
        input.requestFocus();
        return false;
    }

    // Validate registration inputs
    private boolean validateInputs(String fullName, String email, String utarId,
                                   String phone, String plateNumber,
                                   String password, String confirmPassword) {

        clearErrors();

        if (!ValidationUtils.isValidFullName(fullName)) {
            return showFieldError(fullNameLayout, etFullName, "Please enter your full name.");
        }

        if (!ValidationUtils.isValidStudentEmail(email)) {
            return showFieldError(emailLayout, etEmail, "Please enter a valid @1utar.my email.");
        }

        if (!ValidationUtils.isValidUtarId(utarId)) {
            return showFieldError(utarIdLayout, etUtarId, "UTAR ID must contain exactly 7 digits.");
        }

        if (!ValidationUtils.isValidPhone(phone)) {
            return showFieldError(phoneLayout, etPhone, "Please enter a valid Malaysian mobile number.");
        }

        if (!ValidationUtils.isValidPlateNumber(plateNumber)) {
            return showFieldError(plateNumberLayout, etPlateNumber, "Please enter a valid vehicle plate number.");
        }

        if (!ValidationUtils.isValidPassword(password)) {
            return showFieldError(passwordLayout, etPassword, "Password must be at least 8 characters.");
        }

        if (!ValidationUtils.isPasswordMatched(password, confirmPassword)) {
            return showFieldError(confirmPasswordLayout, etConfirmPassword, "Passwords do not match.");
        }

        return true;
    }

    // Register a new student account
    private void registerUser() {
        if (isRegistering) return;

        String fullName = getText(etFullName).trim();
        String email = ValidationUtils.normalizeEmail(getText(etEmail));
        String utarId = getText(etUtarId).trim();
        String phone = getText(etPhone).trim();
        String plateNumber = getText(etPlateNumber).trim();
        String password = getText(etPassword);
        String confirmPassword = getText(etConfirmPassword);

        if (!validateInputs(fullName, email, utarId, phone, plateNumber, password, confirmPassword)) {
            return;
        }

        if (auth.getCurrentUser() != null) {
            showErrorDialog("Please sign out of your current account before registering.");
            return;
        }

        String normalizedPlate = ValidationUtils.normalizePlateNumber(plateNumber);

        setLoading(true);

        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser firebaseUser = result.getUser();

                    if (firebaseUser == null) {
                        auth.signOut();
                        setLoading(false);
                        showErrorDialog("Unable to retrieve the registered account.");
                        return;
                    }

                    User user = new User(
                            firebaseUser.getUid(),
                            fullName,
                            email,
                            utarId,
                            phone
                    );

                    saveUserProfile(firebaseUser, user, normalizedPlate);
                })
                .addOnFailureListener(e -> {
                    setLoading(false);

                    if (e instanceof FirebaseAuthUserCollisionException) {
                        emailLayout.setError("This email is already registered.");
                        etEmail.requestFocus();
                    } else {
                        showErrorDialog("Unable to create your account. Please check your connection and try again.");
                    }
                });
    }

    // Save user and optional vehicle to Firestore
    private void saveUserProfile(FirebaseUser firebaseUser, User user, String plateNumber) {
        repository.createUserProfile(user, plateNumber)
                .addOnSuccessListener(unused -> sendVerificationEmail(firebaseUser))
                .addOnFailureListener(e -> rollbackRegistration(firebaseUser));
    }

    // Attempt to remove the newly created account if profile creation fails
    private void rollbackRegistration(FirebaseUser firebaseUser) {
        firebaseUser.delete()
                .addOnSuccessListener(unused -> {
                    auth.signOut();
                    setLoading(false);
                    showErrorDialog("Unable to save your profile. Please try registering again.");
                })
                .addOnFailureListener(e -> {
                    auth.signOut();
                    setLoading(false);
                    showErrorDialog("Registration could not be completed. Please contact UPark support before trying again.");
                });
    }

    // Send email verification
    private void sendVerificationEmail(FirebaseUser firebaseUser) {
        firebaseUser.sendEmailVerification()
                .addOnSuccessListener(unused -> {
                    auth.signOut();
                    setLoading(false);
                    showRegistrationSuccess();
                })
                .addOnFailureListener(e -> {
                    auth.signOut();
                    setLoading(false);

                    new MaterialAlertDialogBuilder(this)
                            .setTitle("Account Created")
                            .setMessage("Your account has been created, but the verification email could not be sent. Please sign in to request another verification email.")
                            .setCancelable(false)
                            .setPositiveButton("Back to Login", (dialog, which) -> finish())
                            .show();
                });
    }

    // Display registration success dialog
    private void showRegistrationSuccess() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Registration Successful")
                .setMessage("A verification email has been sent to your UTAR email address. Please verify your email before signing in.")
                .setCancelable(false)
                .setPositiveButton("Back to Login", (dialog, which) -> finish())
                .show();
    }

    // Display general error dialog
    private void showErrorDialog(String message) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Registration Failed")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    // Manage loading state
    private void setLoading(boolean loading) {
        isRegistering = loading;

        btnRegister.setEnabled(!loading);
        btnRegister.setText(loading ? "Creating Account..." : "Create Account");

        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);

        fullNameLayout.setEnabled(!loading);
        emailLayout.setEnabled(!loading);
        utarIdLayout.setEnabled(!loading);
        phoneLayout.setEnabled(!loading);
        plateNumberLayout.setEnabled(!loading);
        passwordLayout.setEnabled(!loading);
        confirmPasswordLayout.setEnabled(!loading);
        etFullName.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        etUtarId.setEnabled(!loading);
        etPhone.setEnabled(!loading);
        etPlateNumber.setEnabled(!loading);
        etPassword.setEnabled(!loading);
        etConfirmPassword.setEnabled(!loading);

        findViewById(R.id.tvBack).setEnabled(!loading);
        findViewById(R.id.tvLogin).setEnabled(!loading);
    }
}
