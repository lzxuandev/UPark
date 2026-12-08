package com.assignment.upark;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

/** My Permits screen backed by the current user's Firestore permit records. */
public class PermitActivity extends AppCompatActivity {
    private final List<PermitObjectActivity> allPermits = new ArrayList<>();
    private PermitRepositoryActivity repository;
    private PermitAdapterActivity adapter;
    private RecyclerView permitList;
    private TextView emptyMessage;
    private String selectedStatus = PermitObjectActivity.STATUS_ACTIVE;
    private boolean loadingFailed;

    @Override protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_permit);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Please sign in to view permits.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        repository = new PermitRepositoryActivity();
        permitList = findViewById(R.id.permitScroll);
        emptyMessage = findViewById(R.id.emptyPermit);
        permitList.setLayoutManager(new LinearLayoutManager(this));
        permitList.setHasFixedSize(true);
        adapter = new PermitAdapterActivity();
        permitList.setAdapter(adapter);

        findViewById(R.id.buyBtn).setOnClickListener(v ->
                startActivity(new Intent(this, PurchaseActivity.class)));

        TabLayout tabs = findViewById(R.id.permitTabs);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                selectedStatus = statusForPosition(tab.getPosition());
                displayFilteredPermits();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });
        tabs.selectTab(tabs.getTabAt(0)); // XML order is Active, Pending, Expired.
    }

    @Override protected void onResume() {
        super.onResume();
        if (repository != null) loadPermits();
    }

    private void loadPermits() {
        loadingFailed = false;
        permitList.setVisibility(View.GONE);
        emptyMessage.setVisibility(View.VISIBLE);
        emptyMessage.setText("Loading permits…");

        repository.getCurrentUserPermits()
                .addOnSuccessListener(this, permits -> {
                    allPermits.clear();
                    allPermits.addAll(permits);
                    displayFilteredPermits();
                })
                .addOnFailureListener(this, error -> {
                    loadingFailed = true;
                    allPermits.clear();
                    displayFilteredPermits();
                    Toast.makeText(this, "Unable to load permits: " + error.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private String statusForPosition(int position) {
        if (position == 0) return PermitObjectActivity.STATUS_ACTIVE;
        if (position == 1) return PermitObjectActivity.STATUS_PENDING;
        return PermitObjectActivity.STATUS_EXPIRED;
    }

    private void displayFilteredPermits() {
        List<PermitObjectActivity> filtered = new ArrayList<>();
        for (PermitObjectActivity permit : allPermits) {
            if (selectedStatus.equals(permit.getDisplayStatus())) filtered.add(permit);
        }

        adapter.setPermits(filtered);
        boolean empty = filtered.isEmpty();
        permitList.setVisibility(empty ? View.GONE : View.VISIBLE);
        emptyMessage.setVisibility(empty ? View.VISIBLE : View.GONE);

        if (empty && !loadingFailed) {
            emptyMessage.setText("No " + selectedStatus.toLowerCase() + " permits");
        } else if (loadingFailed) {
            emptyMessage.setText("Could not load permits. Check your connection and try again.");
        }
    }
}