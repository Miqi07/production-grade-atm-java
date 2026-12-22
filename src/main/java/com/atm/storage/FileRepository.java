package com.atm.storage;

import com.atm.model.BankAccount;
import com.atm.model.BankCard;
import com.atm.model.Transaction;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FileRepository {
    private final Path dataDirectory;
    private final Map<Long, BankAccount> accounts = new LinkedHashMap<>();
    private final Map<String, BankCard> cards = new LinkedHashMap<>();

    public FileRepository(Path dataDirectory) throws IOException {
        this.dataDirectory = dataDirectory;
        Files.createDirectories(dataDirectory);
        loadAccounts();
        loadCards();
    }

    public synchronized BankAccount getAccount(long accountNumber) { return accounts.get(accountNumber); }
    public synchronized BankCard getCard(String cardNumber) { return cards.get(cardNumber); }
    public synchronized Map<Long, BankAccount> getAccounts() { return new LinkedHashMap<>(accounts); }
    public synchronized Map<String, BankCard> getCards() { return new LinkedHashMap<>(cards); }

    public synchronized void saveAccount(BankAccount account) throws IOException {
        accounts.put(account.getAccountNumber(), account);
        writeAccounts();
    }

    public synchronized void saveCard(BankCard card) throws IOException {
        cards.put(card.getCardNumber(), card);
        writeCards();
    }

    public synchronized void appendTransaction(Transaction transaction) throws IOException {
        Path file = dataDirectory.resolve("transactions.csv");
        if (Files.notExists(file)) {
            Files.writeString(file, "id,type,source_account,target_account,amount_cents,timestamp,success,reason\n",
                    StandardCharsets.UTF_8);
        }
        String reason = transaction.reason() == null ? "" : transaction.reason().replace(",", " ");
        String line = String.join(",", transaction.id(), transaction.type(),
                Long.toString(transaction.sourceAccount()),
                transaction.targetAccount() == null ? "" : transaction.targetAccount().toString(),
                Long.toString(transaction.amountCents()), transaction.timestamp().toString(),
                Boolean.toString(transaction.success()), reason) + "\n";
        Files.writeString(file, line, StandardCharsets.UTF_8,
                StandardOpenOption.APPEND);
    }

    public synchronized List<String> readTransactions() throws IOException {
        Path file = dataDirectory.resolve("transactions.csv");
        if (Files.notExists(file)) return List.of();
        return Files.readAllLines(file, StandardCharsets.UTF_8);
    }

    private void loadAccounts() throws IOException {
        Path file = dataDirectory.resolve("accounts.csv");
        if (Files.notExists(file)) return;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8).subList(1,
                Math.max(1, Files.readAllLines(file, StandardCharsets.UTF_8).size()))) {
            if (line.isBlank()) continue;
            String[] parts = line.split(",", -1);
            BankAccount account = new BankAccount(Long.parseLong(parts[0]), parts[1],
                    Long.parseLong(parts[2]), Long.parseLong(parts[3]),
                    parts[4].isBlank() ? LocalDate.now() : LocalDate.parse(parts[4]));
            accounts.put(account.getAccountNumber(), account);
        }
    }

    private void loadCards() throws IOException {
        Path file = dataDirectory.resolve("cards.csv");
        if (Files.notExists(file)) return;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8).subList(1,
                Math.max(1, Files.readAllLines(file, StandardCharsets.UTF_8).size()))) {
            if (line.isBlank()) continue;
            String[] parts = line.split(",", -1);
            BankCard card = new BankCard(parts[0], Long.parseLong(parts[1]),
                    parts[2], parts[3], Integer.parseInt(parts[4]), Boolean.parseBoolean(parts[5]));
            cards.put(card.getCardNumber(), card);
        }
    }

    private void writeAccounts() throws IOException {
        StringBuilder data = new StringBuilder(
                "account_number,owner_name,balance_cents,daily_withdrawn_cents,withdrawal_date\n");
        for (BankAccount account : accounts.values()) {
            data.append(account.getAccountNumber()).append(',')
                    .append(escape(account.getOwnerName())).append(',')
                    .append(account.getBalanceCents()).append(',')
                    .append(account.getDailyWithdrawnCents()).append(',')
                    .append(account.getWithdrawalDate()).append('\n');
        }
        writeAtomic(dataDirectory.resolve("accounts.csv"), data.toString());
    }

    private void writeCards() throws IOException {
        StringBuilder data = new StringBuilder(
                "card_number,account_number,pin_hash,pin_salt,failed_attempts,blocked\n");
        for (BankCard card : cards.values()) {
            data.append(card.getCardNumber()).append(',')
                    .append(card.getAccountNumber()).append(',')
                    .append(card.getPinHash()).append(',')
                    .append(card.getPinSalt()).append(',')
                    .append(card.getFailedAttempts()).append(',')
                    .append(card.isBlocked()).append('\n');
        }
        writeAtomic(dataDirectory.resolve("cards.csv"), data.toString());
    }

    private void writeAtomic(Path file, String content) throws IOException {
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, content, StandardCharsets.UTF_8);
        try {
            Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException e) {
            Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String escape(String value) {
        return value.replace(",", " ");
    }
}
