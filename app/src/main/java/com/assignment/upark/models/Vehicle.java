package com.assignment.upark.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

public class Vehicle {

    @DocumentId
    private String uid;

    private String plateNumber;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Required for Firestore deserialization
    public Vehicle() {
    }

    // Constructor for vehicle registration
    public Vehicle(String uid, String plateNumber) {
        this.uid = uid;
        this.plateNumber = plateNumber;
    }

    public String getUid() { return uid; }

    public void setUid(String uid) { this.uid = uid; }

    public String getPlateNumber() { return plateNumber; }

    public void setPlateNumber(String plateNumber) { this.plateNumber = plateNumber; }

    public Timestamp getCreatedAt() { return createdAt; }

    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }

    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}