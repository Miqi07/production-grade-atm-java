package com.atm.model;

import java.util.Objects;

public final class BankCard {
    private final String cardNumber;
    private final long accountNumber;
    private final String pinHash;
    private final String pinSalt;
    private int failedAttempts;
    private boolean blocked;

    public BankCard(String cardNumber, long accountNumber, String pinHash, String pinSalt) {
        this(cardNumber, accountNumber, pinHash, pinSalt, 0, false);
    }

    public BankCard(String cardNumber, long accountNumber, String pinHash, String pinSalt,
                    int failedAttempts, boolean blocked) {
        if (cardNumber == null || !cardNumber.matches("\\d{12,19}"))
            throw new IllegalArgumentException("Card number must contain 12 to 19 digits");
        if (accountNumber <= 0) throw new IllegalArgumentException("Account number must be positive");
        this.cardNumber = cardNumber;
        this.accountNumber = accountNumber;
        this.pinHash = Objects.requireNonNull(pinHash);
        this.pinSalt = Objects.requireNonNull(pinSalt);
        this.failedAttempts = failedAttempts;
        this.blocked = blocked;
    }

    public synchronized boolean isBlocked() { return blocked; }
    public synchronized int getFailedAttempts() { return failedAttempts; }
    public synchronized void recordFailedAttempt(int maxAttempts) {
        if (blocked) return;
        failedAttempts++;
        if (failedAttempts >= maxAttempts) blocked = true;
    }
    public synchronized void resetFailedAttempts() { failedAttempts = 0; }
    public String getCardNumber() { return cardNumber; }
    public long getAccountNumber() { return accountNumber; }
    public String getPinHash() { return pinHash; }
    public String getPinSalt() { return pinSalt; }
}
