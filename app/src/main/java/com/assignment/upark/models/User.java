package com.assignment.upark.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

public class User {

    public static final String ROLE_STUDENT = "student";
    public static final String ROLE_STAFF = "staff";
    public static final String ROLE_GUARD = "guard";
    public static final String ROLE_ADMIN = "admin";

    @DocumentId
    private String uid;

    private String fullName;
    private String email;
    private String utarId;
    private String phone;
    private String role;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Required for Firestore deserialization
    public User() {
    }

    // Constructor for new student registration
    public User(String uid, String fullName, String email, String utarId, String phone) {
        this.uid = uid;
        this.fullName = fullName;
        this.email = email;
        this.utarId = utarId;
        this.phone = phone;
        this.role = ROLE_STUDENT;
    }

    public String getUid() { return uid; }

    public void setUid(String uid) { this.uid = uid; }

    public String getFullName() { return fullName; }

    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email; }

    public String getUtarId() { return utarId; }

    public void setUtarId(String utarId) { this.utarId = utarId; }

    public String getPhone() { return phone; }

    public void setPhone(String phone) { this.phone = phone; }

    public String getRole() { return role; }

    public void setRole(String role) { this.role = role; }

    public Timestamp getCreatedAt() { return createdAt; }

    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }

    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}