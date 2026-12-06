package com.assignment.upark.utils;

import android.util.Patterns;

import java.util.Locale;

public final class ValidationUtils {

    private ValidationUtils() {}

    public static boolean isValidFullName(String name) {
        return name != null && !name.trim().isEmpty();
    }

    public static boolean isValidStudentEmail(String email) {
        if (email == null) return false;

        email = email.trim().toLowerCase(Locale.ROOT);

        return Patterns.EMAIL_ADDRESS.matcher(email).matches()
                && email.endsWith("@1utar.my");
    }

    public static boolean isValidUtarId(String utarId) {
        return utarId != null && utarId.matches("[0-9]{7}");
    }

    public static boolean isValidPhone(String phone) {
        return phone != null
                && phone.matches("(?:0|\\+60)1[0-9]{8,9}");
    }

    public static boolean isValidPlateNumber(String plateNumber) {
        return plateNumber != null
                && (plateNumber.trim().isEmpty()
                || plateNumber.matches("[A-Za-z0-9 ]{1,15}"));
    }

    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 8;
    }

    public static boolean isPasswordMatched(String password, String confirmPassword) {
        return password != null && password.equals(confirmPassword);
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizePlateNumber(String plateNumber) {
        return plateNumber.trim().toUpperCase(Locale.ROOT).replace(" ", "");
    }
}