package com.assignment.upark;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.assignment.upark.map.ui.MapActivity;
import com.assignment.upark.models.User;
import com.assignment.upark.repositories.UserRepository;
import com.assignment.upark.utils.SessionManager;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class HomeActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private UserRepository userRepository;
    private PermitRepositoryActivity permitRepository;

    private boolean isBalanceVisible = true;
    private String currentUserName = "Guest";
    private String currentPlateNumber = "No Vehicle";
    private String currentValidUntil = "No active permit";
    private String currentPermitStatus = "Inactive";

    private TextView tvWelcome, tvProfileName, tvBalance, tvPlateNumber, tvValidUntil, tvPermitStatus;

    private final ActivityResultLauncher<Intent> topUpLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            double addedAmount = result.getData().getDoubleExtra("TOP_UP_AMOUNT", 0.0);
                            if (addedAmount > 0) {
                                DemoWalletActivity.addTopUp(addedAmount);
                                isBalanceVisible = true;
                                updateBalanceDisplay();
                            }
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_home);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        DemoWalletActivity.init(this);
        sessionManager = new SessionManager(this);
        userRepository = new UserRepository(this);
        permitRepository = new PermitRepositoryActivity();

        LinearLayout layoutProfile = findViewById(R.id.layoutProfile);
        tvWelcome = findViewById(R.id.tvWelcome);
        tvProfileName = findViewById(R.id.tvProfileName);
        tvBalance = findViewById(R.id.tvBalance);
        tvPlateNumber = findViewById(R.id.tvPlateNumber);
        tvValidUntil = findViewById(R.id.tvValidUntil);
        tvPermitStatus = findViewById(R.id.tvPermitStatus);

        ImageView btnToggleBalance = findViewById(R.id.btnToggleBalance);
        Button btnTopUp = findViewById(R.id.btnTopUp);

        LinearLayout cardParkingPermit = findViewById(R.id.cardParkingPermit);
        LinearLayout cardFindParking = findViewById(R.id.cardFindParking);
        LinearLayout cardBuyPermit = findViewById(R.id.cardBuyPermit);
        LinearLayout cardMyESticker = findViewById(R.id.cardMyESticker);

        LinearLayout navHome = findViewById(R.id.navHome);
        LinearLayout navMap = findViewById(R.id.navMap);
        LinearLayout navSettings = findViewById(R.id.navSettings);

        // 1. Upper-Right Profile Tap -> Opens ProfileActivity
        layoutProfile.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, ProfileActivity.class)));

        // 2. Eye Icon Toggle for Balance Visibility
        btnToggleBalance.setOnClickListener(v -> {
            isBalanceVisible = !isBalanceVisible;
            updateBalanceDisplay();
        });

        // 3. "+ Top Up" Button -> Opens TopUpActivity
        btnTopUp.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, TopUpActivity.class);
            intent.putExtra("CURRENT_BALANCE", DemoWalletActivity.getBalanceRinggit());
            topUpLauncher.launch(intent);
        });

        // 4. Function Cards Navigation & Prototype QR Dialog
        cardFindParking.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, MapActivity.class)));

        cardBuyPermit.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, PurchaseActivity.class)));

        // Tapping Parking Permit card opens teammate's PermitActivity (My Permits list)
        cardParkingPermit.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, PermitActivity.class)));

        // Tapping My E-Sticker opens the QR Code popup with live permit details
        cardMyESticker.setOnClickListener(v -> showEStickerQrDialog());

        // 5. Bottom Navigation Bar
        navHome.setOnClickListener(v ->
                Toast.makeText(this, "Already on Homepage", Toast.LENGTH_SHORT).show());

        navMap.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, MapActivity.class)));

        navSettings.setOnClickListener(v ->
                Toast.makeText(this, "Settings clicked", Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        DemoWalletActivity.init(this);
        loadUserDashboardData();
    }

    private void loadUserDashboardData() {
        updateBalanceDisplay();

        if (!sessionManager.isLoggedIn()) {
            currentUserName = "Guest";
            currentPlateNumber = "Not Logged In";
            currentPermitStatus = "Inactive";
            currentValidUntil = "Sign in to view permit";

            tvWelcome.setText("Welcome, Guest!");
            tvProfileName.setText("Guest");
            tvPlateNumber.setText(currentPlateNumber);
            tvPermitStatus.setText(currentPermitStatus);
            tvValidUntil.setText(currentValidUntil);
            return;
        }

        // 1. Load cached + live User Name
        userRepository.getCachedUser().addOnSuccessListener(this, cachedUser -> {
            if (cachedUser != null && cachedUser.getFullName() != null) {
                applyUserToUi(cachedUser);
            }
        });

        sessionManager.validateSession().addOnSuccessListener(this, user -> {
            if (user != null && user.getFullName() != null) {
                applyUserToUi(user);
            }
        });

        // 2. Load registered Vehicle Plate
        userRepository.getVehicle().addOnSuccessListener(this, vehicle -> {
            if (vehicle != null && vehicle.getPlateNumber() != null && !vehicle.getPlateNumber().isEmpty()) {
                currentPlateNumber = vehicle.getPlateNumber();
            } else {
                currentPlateNumber = "No vehicle registered";
            }
            tvPlateNumber.setText(currentPlateNumber);
        });

        // 3. Load latest Active Permit from Firestore via teammate's PermitRepository
        permitRepository.getCurrentUserPermits().addOnSuccessListener(this, permits -> {
            PermitObjectActivity activePermit = null;
            for (PermitObjectActivity permit : permits) {
                if (PermitObjectActivity.STATUS_ACTIVE.equals(permit.getDisplayStatus())) {
                    activePermit = permit;
                    break;
                }
            }

            if (activePermit != null) {
                currentPermitStatus = "Active";
                tvPermitStatus.setText("Active");
                if (activePermit.getVehiclePlate() != null && !activePermit.getVehiclePlate().isEmpty()) {
                    currentPlateNumber = activePermit.getVehiclePlate();
                    tvPlateNumber.setText(currentPlateNumber);
                }
                if (activePermit.getExpiryDate() != null) {
                    String formatted = new SimpleDateFormat("d MMMM yyyy", Locale.getDefault())
                            .format(activePermit.getExpiryDate());
                    currentValidUntil = "Valid Until: " + formatted;
                } else {
                    currentValidUntil = "Active Permit";
                }
            } else {
                currentPermitStatus = "No Active Permit";
                currentValidUntil = "Tap Buy Permit to purchase";
                tvPermitStatus.setText("Inactive");
            }
            tvValidUntil.setText(currentValidUntil);
        });
    }

    private void applyUserToUi(User user) {
        currentUserName = user.getFullName();
        tvWelcome.setText("Welcome back " + currentUserName + "!");

        String[] nameParts = currentUserName.trim().split("\\s+");
        tvProfileName.setText(nameParts[0]);
    }

    private void showEStickerQrDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_e_sticker, null);

        TextView tvStickerPlate = dialogView.findViewById(R.id.tvStickerPlate);
        TextView tvStickerOwner = dialogView.findViewById(R.id.tvStickerOwner);
        TextView tvStickerExpiry = dialogView.findViewById(R.id.tvStickerExpiry);

        if (tvStickerPlate != null) tvStickerPlate.setText(currentPlateNumber);
        if (tvStickerOwner != null) tvStickerOwner.setText("Holder: " + currentUserName);
        if (tvStickerExpiry != null) tvStickerExpiry.setText(currentValidUntil);

        new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Close", null)
                .show();
    }

    private void updateBalanceDisplay() {
        if (isBalanceVisible) {
            tvBalance.setText(String.format(Locale.US, "RM %.2f", DemoWalletActivity.getBalanceRinggit()));
        } else {
            tvBalance.setText("RM ****");
        }
    }
}