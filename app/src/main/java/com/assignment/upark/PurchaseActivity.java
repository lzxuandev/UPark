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

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.ViewGroup;

import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

/** Purchase screen with persistent demo balance and Firestore permit creation. */
public class PurchaseActivity extends AppCompatActivity {
    // Prices (in cents)
    private static final long DAILY_PRICE_CENTS = 500L;        // RM 5.00 per day
    private static final long SHORT_SEM_PRICE_CENTS = 5000L;   // RM 50.00 per semester (7 weeks)
    private static final long LONG_SEM_PRICE_CENTS = 10000L;   // RM 100.00 per semester (14 weeks)

    // Periods
    private static final int SHORT_SEM_WEEKS = 7;
    private static final int LONG_SEM_WEEKS = 14;

    // Spinner positions
    private static final int TYPE_DAILY = 0;
    private static final int TYPE_SHORT_SEM = 1;
    private static final int TYPE_LONG_SEM = 2;

    private UserRepository userRepository;
    private PermitRepositoryActivity permitRepository;

    private Spinner permitTypeSpinner;
    private TextView balanceText;
    private TextView priceText;
    private TextView vehicleText;
    private TextView dateLabel;
    private TextView dateText;
    private TextView periodText;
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

        findViewById(android.R.id.content).setBackgroundColor(color(R.color.background));
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(true);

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
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(color(R.color.background));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(12), dp(20), dp(24));
        scroll.addView(content);

        // ---- Back + heading
        TextView back = new TextView(this);
        back.setText("‹ Back");
        back.setTextSize(16);
        back.setTypeface(Typeface.DEFAULT_BOLD);
        back.setTextColor(color(R.color.primary));
        back.setGravity(Gravity.CENTER_VERTICAL);
        back.setMinHeight(dp(48));
        back.setOnClickListener(v -> finish());
        content.addView(back, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView heading = new TextView(this);
        heading.setText("Purchase Permit");
        heading.setTextSize(28);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setTextColor(color(R.color.text_primary));
        heading.setPadding(0, dp(4), 0, dp(4));
        content.addView(heading, fullWidthWrap());

        TextView sub = new TextView(this);
        sub.setText("Choose a permit for your registered vehicle.");
        sub.setTextSize(14);
        sub.setTextColor(color(R.color.text_secondary));
        sub.setPadding(0, 0, 0, dp(16));
        content.addView(sub, fullWidthWrap());

        // ---- Wallet balance card (blue)
        MaterialCardView balanceCard = new MaterialCardView(this);
        balanceCard.setCardBackgroundColor(color(R.color.primary));
        balanceCard.setRadius(dp(20));
        balanceCard.setCardElevation(0);
        balanceCard.setStrokeWidth(0);

        LinearLayout balanceInner = new LinearLayout(this);
        balanceInner.setOrientation(LinearLayout.VERTICAL);
        balanceInner.setPadding(dp(20), dp(18), dp(20), dp(18));

        TextView balanceCaption = new TextView(this);
        balanceCaption.setText("Wallet balance");
        balanceCaption.setTextSize(13);
        balanceCaption.setTextColor(color(R.color.primary_light));
        balanceInner.addView(balanceCaption, fullWidthWrap());

        balanceText = new TextView(this);
        balanceText.setText("RM 75.00");
        balanceText.setTextSize(32);
        balanceText.setTypeface(Typeface.DEFAULT_BOLD);
        balanceText.setTextColor(color(R.color.white));
        balanceInner.addView(balanceText, fullWidthWrap());

        balanceCard.addView(balanceInner);
        content.addView(balanceCard, fullWidthWrap());

        // ---- Details card (white)
        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(color(R.color.white));
        card.setRadius(dp(20));
        card.setCardElevation(0);
        card.setStrokeColor(color(R.color.border));
        card.setStrokeWidth(dp(1));
        LinearLayout.LayoutParams cardParams = fullWidthWrap();
        cardParams.topMargin = dp(16);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(20), dp(16), dp(20), dp(20));
        card.addView(inner);
        content.addView(card, cardParams);

        addCaption(inner, "Registered vehicle");
        vehicleText = addLabel(inner, "Loading registered vehicle…");

        addDivider(inner);

        addCaption(inner, "Permit type");
        permitTypeSpinner = new Spinner(this);
        String[] types = {
                "Daily (RM 5.00 per day)",
                "Short semester (RM 50.00, 7 weeks)",
                "Long semester (RM 100.00, 14 weeks)"
        };
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, types) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                TextView t = (TextView) super.getView(position, convertView, parent);
                t.setTextColor(color(R.color.text_primary));
                return t;
            }
            @Override public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView t = (TextView) super.getDropDownView(position, convertView, parent);
                t.setTextColor(color(R.color.text_primary));
                t.setBackgroundColor(color(R.color.white));
                t.setPadding(dp(16), dp(12), dp(16), dp(12));
                return t;
            }
        };
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        permitTypeSpinner.setAdapter(typeAdapter);
        permitTypeSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent,
                                                 View view, int position, long id) {
                updateBalanceAndPrice();
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });

        LinearLayout spinnerBox = new LinearLayout(this);
        GradientDrawable outline = new GradientDrawable();
        outline.setColor(color(R.color.white));
        outline.setStroke(dp(1), color(R.color.border));
        outline.setCornerRadius(dp(12));
        spinnerBox.setBackground(outline);
        spinnerBox.setPadding(dp(4), dp(2), dp(4), dp(2));
        spinnerBox.addView(permitTypeSpinner, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
        LinearLayout.LayoutParams boxParams = fullWidthWrap();
        boxParams.topMargin = dp(4);
        inner.addView(spinnerBox, boxParams);

        addDivider(inner);

        dateLabel = addCaption(inner, "Permit date");
        dateText = addLabel(inner, formatDate(selectedStartDate));

        MaterialButton chooseDate = new MaterialButton(this, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        chooseDate.setText("Choose date");
        chooseDate.setAllCaps(false);
        chooseDate.setTextColor(color(R.color.primary));
        chooseDate.setStrokeColor(ColorStateList.valueOf(color(R.color.primary)));
        chooseDate.setCornerRadius(dp(12));
        chooseDate.setOnClickListener(v -> chooseStartDate());
        LinearLayout.LayoutParams dateBtnParams = fullWidthWrap();
        dateBtnParams.topMargin = dp(8);
        inner.addView(chooseDate, dateBtnParams);

        addDivider(inner);

        addCaption(inner, "Validity");
        periodText = addLabel(inner, "");
        periodText.setTextColor(color(R.color.text_secondary));

        addDivider(inner);

        addCaption(inner, "Permit price");
        priceText = addLabel(inner, "RM 5.00");
        priceText.setTextSize(28);
        priceText.setTextColor(color(R.color.primary));

        // ---- Purchase button
        purchaseButton = new MaterialButton(this);
        purchaseButton.setText("Confirm demo purchase");
        purchaseButton.setAllCaps(false);
        purchaseButton.setTextSize(16);
        purchaseButton.setTypeface(Typeface.DEFAULT_BOLD);
        purchaseButton.setTextColor(color(R.color.white));
        ((MaterialButton) purchaseButton).setCornerRadius(dp(14));
        int[][] states = {{-android.R.attr.state_enabled}, {}};
        ((MaterialButton) purchaseButton).setBackgroundTintList(new ColorStateList(states,
                new int[]{color(R.color.text_hint), color(R.color.primary)}));
        purchaseButton.setOnClickListener(v -> confirmPurchase());
        LinearLayout.LayoutParams purchaseParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        purchaseParams.topMargin = dp(20);
        content.addView(purchaseButton, purchaseParams);

        return scroll;
    }

    /** Bold dark value text. */
    private TextView addLabel(LinearLayout parent, String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(17);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setTextColor(color(R.color.text_primary));
        label.setPadding(0, dp(2), 0, dp(2));
        parent.addView(label, fullWidthWrap());
        return label;
    }

    /** Small grey caption above a value. */
    private TextView addCaption(LinearLayout parent, String text) {
        TextView caption = new TextView(this);
        caption.setText(text);
        caption.setTextSize(13);
        caption.setTextColor(color(R.color.text_secondary));
        caption.setPadding(0, dp(2), 0, dp(2));
        parent.addView(caption, fullWidthWrap());
        return caption;
    }

    private void addDivider(LinearLayout parent) {
        View line = new View(this);
        line.setBackgroundColor(color(R.color.border));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        params.topMargin = dp(14);
        params.bottomMargin = dp(14);
        parent.addView(line, params);
    }

    private int color(int res) {
        return ContextCompat.getColor(this, res);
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
            updateBalanceAndPrice();   // also refreshes the date and validity text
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

        new MaterialAlertDialogBuilder(this)
                .setTitle("Confirm permit purchase")
                .setMessage("Purchase a " + selectedTypeName() + " permit for " + formatMoney(price)
                        + " using wallet balance?\n\n" + validityDescription())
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
        permit.setPermitType(permitTypeValue());
        permit.setPermitStatus(PermitObjectActivity.STATUS_ACTIVE);
        permit.setPaymentStatus(PermitObjectActivity.PAYMENT_DEMO_PAID);
        permit.setStartDate(startOfDay(selectedStartDate));
        permit.setExpiryDate(calculateExpiry(selectedStartDate, selectedTypeIndex()));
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

    /**
     * Daily: valid for the chosen day only.
     * Semester: valid from the start date for the full number of weeks (start day counts as day 1).
     */
    private Date calculateExpiry(Date startDate, int typeIndex) {
        Calendar end = Calendar.getInstance();
        end.setTime(startOfDay(startDate));
        if (typeIndex == TYPE_SHORT_SEM) {
            end.add(Calendar.DAY_OF_MONTH, SHORT_SEM_WEEKS * 7 - 1);
        } else if (typeIndex == TYPE_LONG_SEM) {
            end.add(Calendar.DAY_OF_MONTH, LONG_SEM_WEEKS * 7 - 1);
        }
        end.set(Calendar.HOUR_OF_DAY, 23);
        end.set(Calendar.MINUTE, 59);
        end.set(Calendar.SECOND, 59);
        end.set(Calendar.MILLISECOND, 999);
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

    private int selectedTypeIndex() {
        return permitTypeSpinner == null ? TYPE_DAILY : permitTypeSpinner.getSelectedItemPosition();
    }

    /** Value saved to Firestore. Daily = TYPE_SHORT, short semester = TYPE_SHORT_SEM, long semester = TYPE_LONG. */
    private String permitTypeValue() {
        switch (selectedTypeIndex()) {
            case TYPE_SHORT_SEM: return PermitObjectActivity.TYPE_SHORT_SEM;
            case TYPE_LONG_SEM:  return PermitObjectActivity.TYPE_LONG;
            default:             return PermitObjectActivity.TYPE_SHORT;
        }
    }

    private String selectedTypeName() {
        switch (selectedTypeIndex()) {
            case TYPE_SHORT_SEM: return "short semester (7 weeks)";
            case TYPE_LONG_SEM:  return "long semester (14 weeks)";
            default:             return "daily";
        }
    }

    private long selectedPriceCents() {
        switch (selectedTypeIndex()) {
            case TYPE_SHORT_SEM: return SHORT_SEM_PRICE_CENTS;
            case TYPE_LONG_SEM:  return LONG_SEM_PRICE_CENTS;
            default:             return DAILY_PRICE_CENTS;
        }
    }

    private String validityDescription() {
        int type = selectedTypeIndex();
        if (type == TYPE_DAILY) {
            return "Valid on " + formatDate(selectedStartDate) + " only.";
        }
        Date end = calculateExpiry(selectedStartDate, type);
        return "Valid from " + formatDate(selectedStartDate) + " to " + formatDate(end) + ".";
    }

    private void updateBalanceAndPrice() {
        if (balanceText != null) {
            balanceText.setText(formatMoney(DemoWalletActivity.getBalanceCents()));
        }
        if (priceText != null) priceText.setText(formatMoney(selectedPriceCents()));
        if (dateLabel != null) {
            dateLabel.setText(selectedTypeIndex() == TYPE_DAILY ? "Permit date" : "Permit start date");
        }
        if (dateText != null) dateText.setText(formatDate(selectedStartDate));
        if (periodText != null) periodText.setText(validityDescription());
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