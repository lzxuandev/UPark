package com.assignment.upark.repositories;

import android.content.Context;

import com.assignment.upark.database.DatabaseHelper;
import com.assignment.upark.models.User;
import com.assignment.upark.models.Vehicle;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class UserRepository {

    private final FirebaseAuth auth;
    private final FirebaseFirestore firestore;
    private final DatabaseHelper databaseHelper;

    private static final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    public UserRepository(Context context) {
        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        databaseHelper = DatabaseHelper.getInstance(context);
    }

    // Get current authenticated user ID
    private String getCurrentUid() {
        FirebaseUser user = auth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    // Create user profile and optional vehicle
    public Task<Void> createUserProfile(User user, String plateNumber) {
        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null || !currentUser.getUid().equals(user.getUid())) {
            return Tasks.forException(new IllegalStateException("Invalid authenticated user."));
        }

        String uid = currentUser.getUid();

        Map<String, Object> userData = new HashMap<>();
        userData.put("fullName", user.getFullName());
        userData.put("email", currentUser.getEmail());
        userData.put("utarId", user.getUtarId());
        userData.put("phone", user.getPhone());
        userData.put("role", User.ROLE_STUDENT);
        userData.put("createdAt", FieldValue.serverTimestamp());
        userData.put("updatedAt", FieldValue.serverTimestamp());

        DocumentReference userRef = firestore.collection("users").document(uid);

        WriteBatch batch = firestore.batch();
        batch.set(userRef, userData);

        if (plateNumber != null && !plateNumber.trim().isEmpty()) {
            Map<String, Object> vehicleData = new HashMap<>();

            vehicleData.put("plateNumber", normalizePlate(plateNumber));
            vehicleData.put("createdAt", FieldValue.serverTimestamp());
            vehicleData.put("updatedAt", FieldValue.serverTimestamp());

            DocumentReference vehicleRef = firestore.collection("vehicles").document(uid);

            batch.set(vehicleRef, vehicleData);
        }

        return batch.commit();
    }

    // Retrieve user profile from Firestore and cache locally
    public Task<User> getUserProfile() {
        String uid = getCurrentUid();

        if (uid == null) {
            return Tasks.forException(new IllegalStateException("User not logged in."));
        }

        return firestore.collection("users").document(uid)
                .get(Source.SERVER)
                .continueWith(executor, task -> {
                    User user = task.getResult().toObject(User.class);

                    if (user == null) {
                        throw new IllegalStateException("User profile not found.");
                    }

                    if (!uid.equals(getCurrentUid())) {
                        throw new IllegalStateException("User session changed.");
                    }

                    if (!databaseHelper.saveUser(user)) {
                        throw new IllegalStateException("Failed to cache user profile.");
                    }

                    return user;
                });
    }

    // Retrieve locally cached user profile
    public Task<User> getCachedUser() {
        String uid = getCurrentUid();

        if (uid == null) {
            return Tasks.forException(new IllegalStateException("User not logged in."));
        }

        return Tasks.call(executor, () -> {
            FirebaseUser currentUser = auth.getCurrentUser();

            if (currentUser == null
                    || !uid.equals(currentUser.getUid())
                    || !currentUser.isEmailVerified()) {
                throw new IllegalStateException("Invalid user session.");
            }

            return databaseHelper.getUser(uid);
        });
    }

    // Update editable user profile fields
    public Task<User> updateUserProfile(String fullName, String phone) {
        String uid = getCurrentUid();

        if (uid == null) {
            return Tasks.forException(new IllegalStateException("User not logged in."));
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", fullName.trim());
        updates.put("phone", phone.trim());
        updates.put("updatedAt", FieldValue.serverTimestamp());

        return firestore.collection("users").document(uid)
                .update(updates)
                .onSuccessTask(unused -> {
                    if (!uid.equals(getCurrentUid())) {
                        return Tasks.forException(new IllegalStateException("User session changed."));
                    }

                    return getUserProfile();
                });
    }

    // Retrieve registered vehicle
    public Task<Vehicle> getVehicle() {
        String uid = getCurrentUid();

        if (uid == null) {
            return Tasks.forException(new IllegalStateException("User not logged in."));
        }

        return firestore.collection("vehicles").document(uid)
                .get(Source.SERVER)
                .continueWith(task -> {
                    if (!uid.equals(getCurrentUid())) {
                        throw new IllegalStateException("User session changed.");
                    }

                    return task.getResult().toObject(Vehicle.class);
                });
    }

    // Register or update vehicle
    public Task<Void> saveVehicle(String plateNumber) {
        String uid = getCurrentUid();

        if (uid == null) {
            return Tasks.forException(new IllegalStateException("User not logged in."));
        }

        String normalizedPlate = normalizePlate(plateNumber);

        if (!normalizedPlate.matches("[A-Z0-9 ]{1,15}")
                || !normalizedPlate.matches(".*[A-Z0-9].*")) {
            return Tasks.forException(new IllegalArgumentException("Invalid plate number."));
        }

        DocumentReference vehicleRef = firestore.collection("vehicles").document(uid);

        return firestore.runTransaction(transaction -> {
            boolean exists = transaction.get(vehicleRef).exists();

            Map<String, Object> data = new HashMap<>();
            data.put("plateNumber", normalizedPlate);
            data.put("updatedAt", FieldValue.serverTimestamp());

            if (exists) {
                transaction.update(vehicleRef, data);
            } else {
                data.put("createdAt", FieldValue.serverTimestamp());
                transaction.set(vehicleRef, data);
            }

            return null;
        });
    }

    // Clear local profile cache
    public Task<Void> clearCache() {
        return Tasks.call(executor, () -> {
            databaseHelper.clearUsers();
            return null;
        });
    }

    // Normalize vehicle plate number
    private String normalizePlate(String plateNumber) {
        return plateNumber.trim().toUpperCase(Locale.ROOT);
    }
}