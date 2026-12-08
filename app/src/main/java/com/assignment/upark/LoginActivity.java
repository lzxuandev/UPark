package com.assignment.upark;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;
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
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;

import android.content.res.ColorStateList;
import androidx.core.content.ContextCompat;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private UserRepository repository;

    private TextInputEditText etEmail, etPassword;
    private TextInputLayout emailLayout, passwordLayout;

    private MaterialButton btnLogin;
    private ProgressBar progressBar;

    private boolean isLoading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_login);

        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightNavigationBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.loginRoot), (v, insets) -> {
            Insets padding = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(padding.left, padding.top, padding.right, padding.bottom);
            return insets;
        });

        auth = FirebaseAuth.getInstance();
        repository = new UserRepository(this);

        initializeViews();

        btnLogin.setOnClickListener(v -> loginUser());

        findViewById(R.id.tvRegister).setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));

        findViewById(R.id.tvForgotPassword).setOnClickListener(v -> resetPassword());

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

        emailLayout.setBoxStrokeColorStateList(strokeColors);
        passwordLayout.setBoxStrokeColorStateList(strokeColors);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!isLoading) finish();
            }
        });
    }

    // Initialize UI components
    private void initializeViews() {
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);

        btnLogin = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);
    }

    // Retrieve input text
    private String getText(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString();
    }

    // Validate login inputs
    private boolean validateInputs(String email, String password) {
        emailLayout.setError(null);
        passwordLayout.setError(null);

        if (!ValidationUtils.isValidStudentEmail(email)) {
            emailLayout.setError("Please enter a valid @1utar.my email.");
            etEmail.requestFocus();
            return false;
        }

        if (password.isEmpty()) {
            passwordLayout.setError("Please enter your password.");
            etPassword.requestFocus();
            return false;
        }

        return true;
    }

    // Sign in using Firebase Authentication
    private void loginUser() {
        if (isLoading) return;

        String email = ValidationUtils.normalizeEmail(getText(etEmail));
        String password = getText(etPassword);

        if (!validateInputs(email, password)) return;

        setLoading(true, "Signing In...");

        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser firebaseUser = result.getUser();

                    if (firebaseUser == null) {
                        failLogin("Unable to retrieve your account.");
                        return;
                    }

                    checkEmailVerification(firebaseUser);
                })
                .addOnFailureListener(e -> {
                    auth.signOut();
                    setLoading(false, null);

                    if (e instanceof FirebaseAuthInvalidCredentialsException
                            || e instanceof FirebaseAuthInvalidUserException) {
                        passwordLayout.setError("Invalid email or password.");
                    } else {
                        showDialog("Login Failed", "Unable to sign in. Please check your connection and try again.");
                    }
                });
    }

    // Retrieve the latest email verification status
    private void checkEmailVerification(FirebaseUser firebaseUser) {
        firebaseUser.reload()
                .addOnSuccessListener(unused -> {
                    if (!firebaseUser.isEmailVerified()) {
                        showVerificationDialog(firebaseUser);
                        return;
                    }

                    refreshToken(firebaseUser);
                })
                .addOnFailureListener(e ->
                        failLogin("Unable to verify your account status. Please try again."));
    }

    // Refresh Firebase token before accessing Firestore
    private void refreshToken(FirebaseUser firebaseUser) {
        firebaseUser.getIdToken(true)
                .addOnSuccessListener(result -> loadUserProfile())
                .addOnFailureListener(e ->
                        failLogin("Unable to refresh your session. Please try again."));
    }

    // Retrieve Firestore profile and cache it locally
    private void loadUserProfile() {
        repository.getUserProfile()
                .addOnSuccessListener(user -> {
                    if (!User.ROLE_STUDENT.equals(user.getRole())) {
                        failLogin("This account is not supported by the current version of UPark.");
                        return;
                    }

                    navigateToHome();
                })
                .addOnFailureListener(e ->
                        failLogin("Unable to load your user profile. Please try again."));
    }

    // Prompt unverified users to resend verification email
    private void showVerificationDialog(FirebaseUser firebaseUser) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Email Not Verified")
                .setMessage("Please verify your UTAR email address before signing in. Would you like to receive another verification email?")
                .setCancelable(false)
                .setNegativeButton("Cancel", (dialog, which) -> {
                    auth.signOut();
                    setLoading(false, null);
                })
                .setPositiveButton("Resend Email", (dialog, which) ->
                        resendVerificationEmail(firebaseUser))
                .show();
    }

    // Resend email verification
    private void resendVerificationEmail(FirebaseUser firebaseUser) {
        setLoading(true, "Sending Email...");

        firebaseUser.sendEmailVerification()
                .addOnSuccessListener(unused -> {
                    auth.signOut();
                    setLoading(false, null);

                    showDialog("Verification Email Sent",
                            "Please check your UTAR email inbox and verify your account before signing in.");
                })
                .addOnFailureListener(e -> {
                    auth.signOut();
                    setLoading(false, null);

                    showDialog("Unable to Send Email",
                            "Please wait a moment and try again.");
                });
    }

    // Request a password reset email
    private void resetPassword() {
        if (isLoading) return;

        String email = ValidationUtils.normalizeEmail(getText(etEmail));

        emailLayout.setError(null);
        passwordLayout.setError(null);

        if (!ValidationUtils.isValidStudentEmail(email)) {
            emailLayout.setError("Enter your UTAR email to reset your password.");
            etEmail.requestFocus();
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Reset Password")
                .setMessage("Send a password reset email to " + email + "?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Send Email", (dialog, which) ->
                        sendPasswordResetEmail(email))
                .show();
    }

    // Send password reset email through Firebase
    private void sendPasswordResetEmail(String email) {
        setLoading(true, "Sending Email...");

        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> {
                    setLoading(false, null);

                    showDialog("Password Reset Requested",
                            "If an account exists for this email, you will receive a password reset link.");
                })
                .addOnFailureListener(e -> {
                    setLoading(false, null);

                    showDialog("Password Reset Failed",
                            "Unable to process your request. Please try again later.");
                });
    }

    // Handle unsuccessful login
    private void failLogin(String message) {
        auth.signOut();

        repository.clearCache()
                .addOnCompleteListener(task -> {
                    setLoading(false, null);
                    showDialog("Login Failed", message);
                });
    }

    // Navigate to the student home page
    private void navigateToHome() {
        Intent intent = new Intent(LoginActivity.this, HomeActivity.class);

        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        startActivity(intent);
        finish();
    }

    // Display a general dialog
    private void showDialog(String title, String message) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    // Manage loading state
    private void setLoading(boolean loading, String message) {
        isLoading = loading;

        btnLogin.setEnabled(!loading);
        btnLogin.setText(loading ? message : "Sign In");

        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);

        emailLayout.setEnabled(!loading);
        passwordLayout.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);

        findViewById(R.id.tvRegister).setEnabled(!loading);
        findViewById(R.id.tvForgotPassword).setEnabled(!loading);
    }
}
