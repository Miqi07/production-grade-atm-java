package com.atm.service;

import com.atm.model.BankAccount;
import com.atm.model.BankCard;
import com.atm.model.Transaction;
import com.atm.security.PinCrypto;
import com.atm.storage.FileRepository;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class AtmService {
    public static final long DAILY_WITHDRAWAL_LIMIT_CENTS = 500_000;
    private static final int MAX_FAILED_PIN_ATTEMPTS = 3;

    private final FileRepository repository;
    private final long initialCashCents;
    private long cashInMachineCents;
    private String activeCardNumber;
    private final List<Transaction> sessionTransactions = new ArrayList<>();

    public AtmService(FileRepository repository, long initialCashCents) {
        this.repository = repository;
        this.initialCashCents = initialCashCents;
        this.cashInMachineCents = initialCashCents;
    }

    public synchronized boolean authenticate(String cardNumber, String pin) throws IOException {
        ejectCard();
        BankCard card = repository.getCard(cardNumber);
        if (card == null) throw new IllegalArgumentException("Card not found");
        if (card.isBlocked()) throw new IllegalArgumentException("Card is blocked");
        if (!PinCrypto.verify(pin, card.getPinHash(), card.getPinSalt())) {
            card.recordFailedAttempt(MAX_FAILED_PIN_ATTEMPTS);
            repository.saveCard(card);
            throw new IllegalArgumentException(card.isBlocked()
                    ? "Incorrect PIN; card is now blocked"
                    : "Incorrect PIN");
        }
        card.resetFailedAttempts();
        repository.saveCard(card);
        activeCardNumber = cardNumber;
        return true;
    }

    public synchronized long getBalance() {
        requireActiveSession();
        return activeAccount().getBalanceCents();
    }

    public synchronized Transaction withdraw(long amountCents) throws IOException {
        requireActiveSession();
        if (amountCents <= 0) throw new IllegalArgumentException("Amount must be positive");
        if (amountCents % 100 != 0) throw new IllegalArgumentException("Use whole-cent multiples");
        BankAccount account = activeAccount();
        if (amountCents > 50_000) throw new IllegalArgumentException("A single withdrawal cannot exceed 500.00");
        if (account.getDailyWithdrawnCents() + amountCents > DAILY_WITHDRAWAL_LIMIT_CENTS)
            throw new IllegalArgumentException("Daily withdrawal limit exceeded");
        if (amountCents > cashInMachineCents)
            throw new IllegalArgumentException("Insufficient cash in ATM");
        if (!account.withdraw(amountCents))
            throw new IllegalArgumentException("Insufficient account balance");

        cashInMachineCents -= amountCents;
        repository.saveAccount(account);
        Transaction transaction = Transaction.success("WITHDRAW", account.getAccountNumber(), null, amountCents);
        repository.appendTransaction(transaction);
        sessionTransactions.add(transaction);
        return transaction;
    }

    public synchronized Transaction deposit(long amountCents) throws IOException {
        requireActiveSession();
        if (amountCents <= 0) throw new IllegalArgumentException("Amount must be positive");
        BankAccount account = activeAccount();
        account.deposit(amountCents);
        cashInMachineCents += amountCents;
        repository.saveAccount(account);
        Transaction transaction = Transaction.success("DEPOSIT", account.getAccountNumber(), null, amountCents);
        repository.appendTransaction(transaction);
        sessionTransactions.add(transaction);
        return transaction;
    }

    public synchronized Transaction transfer(long targetAccountNumber, long amountCents) throws IOException {
        requireActiveSession();
        if (amountCents <= 0) throw new IllegalArgumentException("Amount must be positive");
        BankAccount source = activeAccount();
        if (targetAccountNumber == source.getAccountNumber())
            throw new IllegalArgumentException("Cannot transfer to the active account");
        BankAccount target = repository.getAccount(targetAccountNumber);
        if (target == null) throw new IllegalArgumentException("Target account not found");
        if (amountCents > source.getBalanceCents())
            throw new IllegalArgumentException("Insufficient account balance");
        if (!source.transferOut(amountCents))
            throw new IllegalArgumentException("Transfer failed");
        target.deposit(amountCents);
        repository.saveAccount(source);
        repository.saveAccount(target);
        Transaction transaction = Transaction.success("TRANSFER", source.getAccountNumber(),
                targetAccountNumber, amountCents);
        repository.appendTransaction(transaction);
        sessionTransactions.add(transaction);
        return transaction;
    }

    public synchronized void ejectCard() {
        activeCardNumber = null;
        sessionTransactions.clear();
    }

    public synchronized long getCashInMachineCents() { return cashInMachineCents; }
    public synchronized boolean isAuthenticated() { return activeCardNumber != null; }
    public synchronized List<Transaction> getSessionTransactions() {
        return List.copyOf(sessionTransactions);
    }

    private BankAccount activeAccount() {
        BankCard card = repository.getCard(activeCardNumber);
        BankAccount account = repository.getAccount(card.getAccountNumber());
        if (account == null) throw new IllegalStateException("Active account no longer exists");
        return account;
    }

    private void requireActiveSession() {
        if (activeCardNumber == null) throw new IllegalStateException("Authenticate before using the ATM");
    }
}
