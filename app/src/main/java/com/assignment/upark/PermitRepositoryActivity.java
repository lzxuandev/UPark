package com.assignment.upark;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Saves permit records in the same Firestore project used by UPark accounts. */
public class PermitRepositoryActivity {
    public static final String COLLECTION_PERMITS = "permits";

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public Task<Void> createPermit(PermitObjectActivity permit) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            return Tasks.forException(new IllegalStateException("Please sign in first."));
        }
        if (permit == null || isBlank(permit.getVehicleId())
                || isBlank(permit.getVehiclePlate()) || permit.getStartDate() == null
                || permit.getExpiryDate() == null || isBlank(permit.getPermitType())) {
            return Tasks.forException(new IllegalArgumentException("Permit information is incomplete."));
        }

        String uid = user.getUid();
        permit.setUserId(uid);
        permit.setCreatedAt(new Date());

        DocumentReference permitRef = firestore.collection(COLLECTION_PERMITS).document();
        permit.setPermitId(permitRef.getId());

        Map<String, Object> data = new HashMap<>();
        data.put("permitId", permit.getPermitId());
        data.put("userId", uid);
        data.put("vehicleId", permit.getVehicleId());
        data.put("vehiclePlate", permit.getVehiclePlate());
        data.put("permitType", permit.getPermitType());
        data.put("permitStatus", permit.getPermitStatus());
        data.put("paymentStatus", permit.getPaymentStatus());
        data.put("startDate", permit.getStartDate());
        data.put("expiryDate", permit.getExpiryDate());
        data.put("priceCents", permit.getPriceCents());
        data.put("createdAt", FieldValue.serverTimestamp());

        return permitRef.set(data);
    }

    public Task<List<PermitObjectActivity>> getCurrentUserPermits() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            return Tasks.forException(new IllegalStateException("Please sign in first."));
        }

        String uid = user.getUid();
        return firestore.collection(COLLECTION_PERMITS)
                .whereEqualTo("userId", uid)
                .get()
                .continueWith(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException() == null
                                ? new IllegalStateException("Could not load permits.")
                                : task.getException();
                    }

                    List<PermitObjectActivity> permits = new ArrayList<>();
                    for (QueryDocumentSnapshot document : task.getResult()) {
                        PermitObjectActivity permit = document.toObject(PermitObjectActivity.class);
                        if (permit.getPermitId() == null || permit.getPermitId().isEmpty()) {
                            permit.setPermitId(document.getId());
                        }
                        permits.add(permit);
                    }
                    return permits;
                });
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}