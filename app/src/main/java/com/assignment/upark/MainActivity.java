package com.assignment.upark;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Navigate directly to the home page
        startActivity(new Intent(MainActivity.this, HomeActivity.class));
        finish();
    }
}