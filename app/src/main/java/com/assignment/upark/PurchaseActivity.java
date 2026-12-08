package com.assignment.upark;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.assignment.upark.models.Vehicle;
import com.assignment.upark.repositories.UserRepository;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Purchase screen with persistent demo balance and Firestore permit creation. */
public class PurchaseActivity extends AppCompatActivity {
    private static final long DAILY_PRICE_CENTS = 500L;      // RM 5.00 demo price
    private static final long SEMESTER_PRICE_CENTS = 3000L;  // RM 30.00 demo price
    private static final int DEMO_SEMESTER_MONTHS = 4;

    private UserRepository userRepository;
    private PermitRepositoryActivity permitRepository;

    private Spinner permitTypeSpinner;
    private TextView balanceText;
    private TextView priceText;
    private TextView vehicleText;
    private TextView dateText;
    private Button purchaseButton;
    private Vehicle registeredVehicle;
    private Date selectedStartDate = todayAtMidnight();
    private boolean purchaseInProgress;

    @Override protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        DemoWalletActivity.init(this);
        userRepository = new UserRepository(getApplicationContext());
        permitRepository = new PermitRepositoryActivity();
        setContentView(createPurchaseLayout());

        View root = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            showMessage("Please sign in before purchasing a permit.");
            finish();
            return;
        }

        updateBalanceAndPrice();
        loadRegisteredVehicle();
    }

    private View createPurchaseLayout() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        content.setPadding(pad, pad, pad, pad);
        scroll.addView(content);

        Button back = new Button(this);
        back.setText("‹ Back");
        back.setOnClickListener(v -> finish());
        content.addView(back, fullWidthWrap());

        TextView heading = new TextView(this);
        heading.setText("Purchase Permit");
        heading.setTextSize(26);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setPadding(0, dp(8), 0, dp(16));
        content.addView(heading, fullWidthWrap());

        balanceText = addLabel(content, "Balance: RM 75.00");

        addLabel(content, "Registered vehicle");
        vehicleText = addLabel(content, "Loading registered vehicle…");

        addLabel(content, "Permit type");
        permitTypeSpinner = new Spinner(this);
        String[] types = {"Short-term / Daily", "Long-term / Semester"};
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, types);
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        permitTypeSpinner.setAdapter(typeAdapter);
        permitTypeSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent,
                                                 View view, int position, long id) {
                updateBalanceAndPrice();
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        content.addView(permitTypeSpinner, fullWidthWrap());

        addLabel(content, "Permit start date");
        dateText = addLabel(content, formatDate(selectedStartDate));
        Button chooseDate = new Button(this);
        chooseDate.setText("Choose date");
        chooseDate.setOnClickListener(v -> chooseStartDate());
        content.addView(chooseDate, fullWidthWrap());

        addLabel(content, "Permit price");
        priceText = addLabel(content, "RM 5.00");

        purchaseButton = new Button(this);
        purchaseButton.setText("Confirm demo purchase");
        purchaseButton.setOnClickListener(v -> confirmPurchase());
        LinearLayout.LayoutParams purchaseParams = fullWidthWrap();
        purchaseParams.topMargin = dp(20);
        content.addView(purchaseButton, purchaseParams);

        return scroll;
    }

    private TextView addLabel(LinearLayout parent, String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(17);
        label.setPadding(0, dp(8), 0, dp(8));
        parent.addView(label, fullWidthWrap());
        return label;
    }

    private LinearLayout.LayoutParams fullWidthWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private void loadRegisteredVehicle() {
        userRepository.getVehicle()
                .addOnSuccessListener(this, vehicle -> {
                    registeredVehicle = vehicle;
                    if (vehicle == null || isBlank(vehicle.getPlateNumber())) {
                        vehicleText.setText("No registered vehicle found. Register a vehicle first.");
                        purchaseButton.setEnabled(false);
                    } else {
                        vehicleText.setText(vehicle.getPlateNumber());
                        purchaseButton.setEnabled(true);
                    }
                })
                .addOnFailureListener(this, error -> {
                    vehicleText.setText("Could not load the registered vehicle.");
                    purchaseButton.setEnabled(false);
                    showMessage("Unable to load your vehicle: " + error.getMessage());
                });
    }

    private void chooseStartDate() {
        Calendar current = Calendar.getInstance();
        current.setTime(selectedStartDate);
        DatePickerDialog picker = new DatePickerDialog(this, (view, year, month, day) -> {
            Calendar selected = Calendar.getInstance();
            selected.set(year, month, day, 0, 0, 0);
            selected.set(Calendar.MILLISECOND, 0);
            selectedStartDate = selected.getTime();
            dateText.setText(formatDate(selectedStartDate));
        }, current.get(Calendar.YEAR), current.get(Calendar.MONTH), current.get(Calendar.DAY_OF_MONTH));
        picker.getDatePicker().setMinDate(System.currentTimeMillis() - 1000L);
        picker.show();
    }

    private void confirmPurchase() {
        if (purchaseInProgress) return;
        if (registeredVehicle == null) {
            showMessage("A registered vehicle is required to purchase a permit.");
            return;
        }

        long price = selectedPriceCents();
        if (DemoWalletActivity.getBalanceCents() < price) {
            showMessage("Your wallet balance is too low. Top it up and try again.");
            return;
        }

        String typeName = isShortTerm() ? "Short-term daily" : "Long-term semester";
        new MaterialAlertDialogBuilder(this)
                .setTitle("Confirm permit purchase")
                .setMessage("Purchase a " + typeName + " permit for " + formatMoney(price)
                        + " using wallet balance?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Confirm", (dialog, which) -> savePurchase(price))
                .show();
    }

    private void savePurchase(long priceCents) {
        if (!DemoWalletActivity.trySpend(priceCents)) {
            updateBalanceAndPrice();
            showMessage("Your wallet balance is too low.");
            return;
        }

        purchaseInProgress = true;
        purchaseButton.setEnabled(false);
        updateBalanceAndPrice();

        PermitObjectActivity permit = new PermitObjectActivity();
        permit.setVehicleId(registeredVehicle.getUid());
        permit.setVehiclePlate(registeredVehicle.getPlateNumber());
        permit.setPermitType(isShortTerm()
                ? PermitObjectActivity.TYPE_SHORT : PermitObjectActivity.TYPE_LONG);
        permit.setPermitStatus(PermitObjectActivity.STATUS_ACTIVE);
        permit.setPaymentStatus(PermitObjectActivity.PAYMENT_DEMO_PAID);
        permit.setStartDate(startOfDay(selectedStartDate));
        permit.setExpiryDate(calculateExpiry(selectedStartDate, isShortTerm()));
        permit.setPriceCents(priceCents);

        permitRepository.createPermit(permit)
                .addOnSuccessListener(this, unused -> {
                    setResult(RESULT_OK);
                    new MaterialAlertDialogBuilder(this)
                            .setTitle("Permit created")
                            .setMessage("Your permit is now active. New balance: "
                                    + formatMoney(DemoWalletActivity.getBalanceCents()))
                            .setPositiveButton("Done", (dialog, which) -> finish())
                            .setCancelable(false)
                            .show();
                })
                .addOnFailureListener(this, error -> {
                    DemoWalletActivity.refund(priceCents);
                    purchaseInProgress = false;
                    purchaseButton.setEnabled(true);
                    updateBalanceAndPrice();
                    showMessage("The permit could not be saved. Your wallet balance was restored. "
                            + error.getMessage());
                });
    }

    private Date calculateExpiry(Date startDate, boolean shortTerm) {
        Calendar end = Calendar.getInstance();
        end.setTime(startOfDay(startDate));
        if (shortTerm) {
            end.set(Calendar.HOUR_OF_DAY, 23);
            end.set(Calendar.MINUTE, 59);
            end.set(Calendar.SECOND, 59);
            end.set(Calendar.MILLISECOND, 999);
        } else {
            end.add(Calendar.MONTH, DEMO_SEMESTER_MONTHS);
            end.set(Calendar.HOUR_OF_DAY, 23);
            end.set(Calendar.MINUTE, 59);
            end.set(Calendar.SECOND, 59);
            end.set(Calendar.MILLISECOND, 999);
        }
        return end.getTime();
    }

    private Date startOfDay(Date date) {
        Calendar start = Calendar.getInstance();
        start.setTime(date);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        return start.getTime();
    }

    private boolean isShortTerm() {
        return permitTypeSpinner == null || permitTypeSpinner.getSelectedItemPosition() == 0;
    }

    private long selectedPriceCents() {
        return isShortTerm() ? DAILY_PRICE_CENTS : SEMESTER_PRICE_CENTS;
    }

    private void updateBalanceAndPrice() {
        if (balanceText != null) {
            balanceText.setText("Wallet balance: " + formatMoney(DemoWalletActivity.getBalanceCents()));
        }
        if (priceText != null) priceText.setText(formatMoney(selectedPriceCents()));
    }

    private String formatMoney(long cents) {
        return String.format(Locale.US, "RM %.2f", cents / 100.0);
    }

    private String formatDate(Date date) {
        return new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(date);
    }

    private Date todayAtMidnight() {
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        return today.getTime();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void showMessage(String message) {
        new MaterialAlertDialogBuilder(this)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }
}