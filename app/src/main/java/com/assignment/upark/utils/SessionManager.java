package com.assignment.upark.utils;

import android.content.Context;

import com.assignment.upark.models.User;
import com.assignment.upark.repositories.UserRepository;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SessionManager {

    private final FirebaseAuth auth;
    private final UserRepository repository;

    public SessionManager(Context context) {
        auth = FirebaseAuth.getInstance();
        repository = new UserRepository(context.getApplicationContext());
    }

    // Check whether a Firebase session exists
    public boolean isLoggedIn() {
        return auth.getCurrentUser() != null;
    }

    // Retrieve the current Firebase user
    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    // Retrieve the current user UID
    public String getCurrentUid() {
        FirebaseUser user = getCurrentUser();
        return user == null ? null : user.getUid();
    }

    // Check the locally available email verification status
    public boolean isEmailVerified() {
        FirebaseUser user = getCurrentUser();
        return user != null && user.isEmailVerified();
    }

    // Validate the current session against Firebase
    public Task<User> validateSession() {
        FirebaseUser user = getCurrentUser();

        if (user == null) {
            return Tasks.forException(new IllegalStateException("No active session."));
        }

        String uid = user.getUid();

        return user.reload().onSuccessTask(unused -> {
            if (!uid.equals(getCurrentUid())) {
                return Tasks.forException(new IllegalStateException("User session changed."));
            }

            if (!user.isEmailVerified()) {
                return Tasks.forException(new IllegalStateException("Email is not verified."));
            }

            return user.getIdToken(true);

        }).onSuccessTask(token -> {
            if (!uid.equals(getCurrentUid())) {
                return Tasks.forException(new IllegalStateException("User session changed."));
            }

            return repository.getUserProfile();

        }).onSuccessTask(profile -> {
            if (!uid.equals(getCurrentUid())) {
                return Tasks.forException(new IllegalStateException("User session changed."));
            }

            if (!User.ROLE_STUDENT.equals(profile.getRole())) {
                return Tasks.forException(new IllegalStateException("Unsupported account role."));
            }

            return Tasks.forResult(profile);
        });
    }

    // Sign out and clear locally cached user data
    public Task<Void> logout() {
        auth.signOut();
        return repository.clearCache();
    }
}