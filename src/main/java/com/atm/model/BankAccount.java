package com.atm.model;

import java.time.LocalDate;
import java.util.Objects;

public final class BankAccount {
    private final long accountNumber;
    private final String ownerName;
    private long balanceCents;
    private long dailyWithdrawnCents;
    private LocalDate withdrawalDate;

    public BankAccount(long accountNumber, String ownerName, long balanceCents) {
        this(accountNumber, ownerName, balanceCents, 0, LocalDate.now());
    }

    public BankAccount(long accountNumber, String ownerName, long balanceCents,
                       long dailyWithdrawnCents, LocalDate withdrawalDate) {
        if (accountNumber <= 0) throw new IllegalArgumentException("Account number must be positive");
        if (ownerName == null || ownerName.isBlank()) throw new IllegalArgumentException("Owner name is required");
        if (balanceCents < 0) throw new IllegalArgumentException("Balance cannot be negative");
        this.accountNumber = accountNumber;
        this.ownerName = ownerName;
        this.balanceCents = balanceCents;
        this.dailyWithdrawnCents = Math.max(0, dailyWithdrawnCents);
        this.withdrawalDate = Objects.requireNonNullElse(withdrawalDate, LocalDate.now());
        resetDailyWithdrawalIfNeeded();
    }

    public synchronized void resetDailyWithdrawalIfNeeded() {
        if (!LocalDate.now().equals(withdrawalDate)) {
            dailyWithdrawnCents = 0;
            withdrawalDate = LocalDate.now();
        }
    }

    public synchronized boolean withdraw(long cents) {
        if (cents <= 0 || cents > balanceCents) return false;
        balanceCents -= cents;
        resetDailyWithdrawalIfNeeded();
        dailyWithdrawnCents += cents;
        return true;
    }

    public synchronized void deposit(long cents) {
        if (cents <= 0) throw new IllegalArgumentException("Deposit amount must be positive");
        balanceCents += cents;
    }

    public synchronized boolean transferOut(long cents) {
        if (cents <= 0 || cents > balanceCents) return false;
        balanceCents -= cents;
        return true;
    }

    public synchronized long getBalanceCents() { return balanceCents; }
    public synchronized long getDailyWithdrawnCents() { resetDailyWithdrawalIfNeeded(); return dailyWithdrawnCents; }
    public synchronized LocalDate getWithdrawalDate() { return withdrawalDate; }
    public long getAccountNumber() { return accountNumber; }
    public String getOwnerName() { return ownerName; }
}
