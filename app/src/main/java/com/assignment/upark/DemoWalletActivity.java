package com.assignment.upark;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public final class DemoWalletActivity {
    private static final String PREFS_NAME = "upark_demo_wallet";
    private static final long STARTING_BALANCE_CENTS = 7500L; // RM 75.00
    private static long balanceCents = STARTING_BALANCE_CENTS;
    private static SharedPreferences prefs;

    private DemoWalletActivity() { }

    /** Call once from HomeActivity / PurchaseActivity so balance persists across restarts. */
    public static synchronized void init(Context context) {
        if (prefs == null && context != null) {
            prefs = context.getApplicationContext()
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        }
        loadForCurrentUser();
    }

    private static String userKey() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return "balance_cents_" + (user != null ? user.getUid() : "guest");
    }

    private static void loadForCurrentUser() {
        if (prefs != null) {
            balanceCents = prefs.getLong(userKey(), STARTING_BALANCE_CENTS);
        }
    }

    private static void saveForCurrentUser() {
        if (prefs != null) {
            prefs.edit().putLong(userKey(), balanceCents).apply();
        }
    }

    public static synchronized long getBalanceCents() {
        loadForCurrentUser();
        return balanceCents;
    }

    public static synchronized double getBalanceRinggit() {
        return getBalanceCents() / 100.0;
    }

    /** Add a top-up amount supplied by TopUpActivity. */
    public static synchronized long addTopUp(double amountInRinggit) {
        loadForCurrentUser();
        if (Double.isNaN(amountInRinggit) || Double.isInfinite(amountInRinggit)
                || amountInRinggit <= 0) {
            return balanceCents;
        }
        balanceCents += Math.round(amountInRinggit * 100.0);
        saveForCurrentUser();
        return balanceCents;
    }

    /** Deduct a permit fee only when the session balance is sufficient. */
    public static synchronized boolean trySpend(long amountCents) {
        loadForCurrentUser();
        if (amountCents <= 0 || balanceCents < amountCents) return false;
        balanceCents -= amountCents;
        saveForCurrentUser();
        return true;
    }

    /** Refund if saving the permit to Firestore fails. */
    public static synchronized void refund(long amountCents) {
        loadForCurrentUser();
        if (amountCents > 0) {
            balanceCents += amountCents;
            saveForCurrentUser();
        }
    }

    /** Useful for a fresh in-app demonstration without restarting the process. */
    public static synchronized void reset() {
        balanceCents = STARTING_BALANCE_CENTS;
        saveForCurrentUser();
    }
}