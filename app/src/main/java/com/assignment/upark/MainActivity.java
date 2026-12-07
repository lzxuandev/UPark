package com.assignment.upark;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import com.assignment.upark.map.ui.MapActivity;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnHome = findViewById(R.id.btnHome);
        Button btnProfile = findViewById(R.id.btnProfile);
        Button btnPurchase = findViewById(R.id.btnPurchase);
        Button btnMap = findViewById(R.id.btnMap);

        btnLogin.setOnClickListener(v -> { Intent intent = new Intent( MainActivity.this, LoginActivity.class);startActivity(intent);});
        btnHome.setOnClickListener(v -> { Intent intent = new Intent(MainActivity.this, HomeActivity.class);startActivity(intent);});
        btnProfile.setOnClickListener(v -> { Intent intent = new Intent(MainActivity.this, ProfileActivity.class); startActivity(intent); });
        btnPurchase.setOnClickListener(v -> {Intent intent = new Intent(MainActivity.this, PurchaseActivity.class);startActivity(intent);});
        btnMap.setOnClickListener(v -> {Intent intent = new Intent(MainActivity.this, MapActivity.class);startActivity(intent);});
    }
}