package com.assignment.upark;

public final class DemoWallet {
    private static final long STARTING_BALANCE_CENTS = 7500L;
    private static long balanceCents = STARTING_BALANCE_CENTS;

    private DemoWallet() { }

    public static synchronized long getBalanceCents() {
        return balanceCents;
    }

    /** Add a fake top-up amount supplied by TopUpActivity. */
    public static synchronized long addTopUp(double amountInRinggit) {
        if (Double.isNaN(amountInRinggit) || Double.isInfinite(amountInRinggit)
                || amountInRinggit <= 0) {
            return balanceCents;
        }
        balanceCents += Math.round(amountInRinggit * 100.0);
        return balanceCents;
    }

    /** Deduct a permit fee only when the session balance is sufficient. */
    public static synchronized boolean trySpend(long amountCents) {
        if (amountCents <= 0 || balanceCents < amountCents) return false;
        balanceCents -= amountCents;
        return true;
    }

    /** Refund if saving the permit to Firestore fails. */
    public static synchronized void refund(long amountCents) {
        if (amountCents > 0) balanceCents += amountCents;
    }

    /** Useful for a fresh in-app demonstration without restarting the process. */
    public static synchronized void reset() {
        balanceCents = STARTING_BALANCE_CENTS;
    }
}
