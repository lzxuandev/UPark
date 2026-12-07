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

import java.util.Locale;

public class HomeActivity extends AppCompatActivity {

    private double currentBalance = 75.00;
    private boolean isBalanceVisible = true;
    private TextView tvBalance;

    private final ActivityResultLauncher<Intent> topUpLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            double addedAmount = result.getData().getDoubleExtra("TOP_UP_AMOUNT", 0.0);
                            if (addedAmount > 0) {
                                currentBalance += addedAmount;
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

        LinearLayout layoutProfile = findViewById(R.id.layoutProfile);
        tvBalance = findViewById(R.id.tvBalance);
        ImageView btnToggleBalance = findViewById(R.id.btnToggleBalance);
        Button btnTopUp = findViewById(R.id.btnTopUp);

        LinearLayout cardParkingPermit = findViewById(R.id.cardParkingPermit);
        LinearLayout cardFindParking = findViewById(R.id.cardFindParking);
        LinearLayout cardBuyPermit = findViewById(R.id.cardBuyPermit);
        LinearLayout cardMyESticker = findViewById(R.id.cardMyESticker);

        LinearLayout navHome = findViewById(R.id.navHome);
        LinearLayout navMap = findViewById(R.id.navMap);
        LinearLayout navSettings = findViewById(R.id.navSettings);

        // 1. Upper-Right Profile Tap Reaction
        layoutProfile.setOnClickListener(v -> showProfileDialog());

        // 2. Eye Icon Toggle for Balance Visibility
        btnToggleBalance.setOnClickListener(v -> {
            isBalanceVisible = !isBalanceVisible;
            updateBalanceDisplay();
        });

        // 3. "+ Top Up" Button -> Opens TopUpActivity
        btnTopUp.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, TopUpActivity.class);
            intent.putExtra("CURRENT_BALANCE", currentBalance);
            topUpLauncher.launch(intent);
        });

        // 4. Function Cards Navigation & Prototype QR Dialog
        cardFindParking.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, MapActivity.class)));

        cardBuyPermit.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, PurchaseActivity.class)));

        cardParkingPermit.setOnClickListener(v -> showEStickerQrDialog());
        cardMyESticker.setOnClickListener(v -> showEStickerQrDialog());

        // 5. Bottom Navigation Bar
        navHome.setOnClickListener(v ->
                Toast.makeText(this, "Already on Homepage", Toast.LENGTH_SHORT).show());

        navMap.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, MapActivity.class)));

        navSettings.setOnClickListener(v ->
                Toast.makeText(this, "Settings clicked", Toast.LENGTH_SHORT).show());
    }

    private void showEStickerQrDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_e_sticker, null);

        new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Close", null)
                .show();
    }

    private void showProfileDialog() {
        new AlertDialog.Builder(this)
                .setTitle("User Profile")
                .setMessage("Name: Jonathan\nRole: Student / Staff\nVehicle Plate: ABC1234")
                .setPositiveButton("Close", null)
                .setNegativeButton("Log Out", (dialog, which) -> {
                    Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
                    startActivity(intent);
                    finish();
                })
                .show();
    }

    private void updateBalanceDisplay() {
        if (isBalanceVisible) {
            tvBalance.setText(String.format(Locale.US, "RM %.2f", currentBalance));
        } else {
            tvBalance.setText("RM ****");
        }
    }
}