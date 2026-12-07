package com.assignment.upark;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;

public class TopUpActivity extends AppCompatActivity {

    private EditText etAmount;
    private RadioButton rbTng, rbMaybank, rbPbe, rbCimb, rbDuitNow;
    private String selectedMethod = "";
    private double currentBalance = 75.00;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_top_up);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        currentBalance = getIntent().getDoubleExtra("CURRENT_BALANCE", 75.00);

        TextView tvCurrentBalance = findViewById(R.id.tvCurrentBalance);
        tvCurrentBalance.setText(String.format(Locale.US, "RM %.2f", currentBalance));

        etAmount = findViewById(R.id.etAmount);
        Button btnBack = findViewById(R.id.btnBack);
        Button btnPreset10 = findViewById(R.id.btnPreset10);
        Button btnPreset20 = findViewById(R.id.btnPreset20);
        Button btnPreset50 = findViewById(R.id.btnPreset50);
        Button btnPreset100 = findViewById(R.id.btnPreset100);
        Button btnConfirmTopUp = findViewById(R.id.btnConfirmTopUp);

        LinearLayout optionTng = findViewById(R.id.optionTng);
        LinearLayout optionMaybank = findViewById(R.id.optionMaybank);
        LinearLayout optionPbe = findViewById(R.id.optionPbe);
        LinearLayout optionCimb = findViewById(R.id.optionCimb);
        LinearLayout optionDuitNow = findViewById(R.id.optionDuitNow);

        rbTng = findViewById(R.id.rbTng);
        rbMaybank = findViewById(R.id.rbMaybank);
        rbPbe = findViewById(R.id.rbPbe);
        rbCimb = findViewById(R.id.rbCimb);
        rbDuitNow = findViewById(R.id.rbDuitNow);

        btnBack.setOnClickListener(v -> finish());

        // Quick preset amount buttons
        btnPreset10.setOnClickListener(v -> etAmount.setText("10.00"));
        btnPreset20.setOnClickListener(v -> etAmount.setText("20.00"));
        btnPreset50.setOnClickListener(v -> etAmount.setText("50.00"));
        btnPreset100.setOnClickListener(v -> etAmount.setText("100.00"));

        // Payment method selection
        optionTng.setOnClickListener(v -> selectPaymentMethod("Touch 'n Go eWallet", rbTng));
        optionMaybank.setOnClickListener(v -> selectPaymentMethod("Maybank2u", rbMaybank));
        optionPbe.setOnClickListener(v -> selectPaymentMethod("Public Bank", rbPbe));
        optionCimb.setOnClickListener(v -> selectPaymentMethod("CIMB Clicks", rbCimb));
        optionDuitNow.setOnClickListener(v -> selectPaymentMethod("DuitNow QR", rbDuitNow));

        // Confirm Top Up
        btnConfirmTopUp.setOnClickListener(v -> processTopUp());
    }

    private void selectPaymentMethod(String methodName, RadioButton selectedRadio) {
        selectedMethod = methodName;
        rbTng.setChecked(false);
        rbMaybank.setChecked(false);
        rbPbe.setChecked(false);
        rbCimb.setChecked(false);
        rbDuitNow.setChecked(false);
        selectedRadio.setChecked(true);
    }

    private void processTopUp() {
        String amountStr = etAmount.getText().toString().trim();

        if (amountStr.isEmpty()) {
            Toast.makeText(this, "Please enter or select a top-up amount", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid amount format", Toast.LENGTH_SHORT).show();
            return;
        }

        if (amount <= 0) {
            Toast.makeText(this, "Amount must be greater than RM 0.00", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedMethod.isEmpty()) {
            Toast.makeText(this, "Please select a payment method", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Top Up Successful")
                .setMessage(String.format(Locale.US,
                        "Added RM %.2f via %s.\nNew Balance: RM %.2f",
                        amount, selectedMethod, currentBalance + amount))
                .setCancelable(false)
                .setPositiveButton("Done", (dialog, which) -> {
                    Intent resultIntent = new Intent();
                    resultIntent.putExtra("TOP_UP_AMOUNT", amount);
                    setResult(RESULT_OK, resultIntent);
                    finish();
                })
                .show();
    }
}