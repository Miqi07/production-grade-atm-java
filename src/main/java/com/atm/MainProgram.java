package com.atm;

import com.atm.model.BankAccount;
import com.atm.model.BankCard;
import com.atm.security.PinCrypto;
import com.atm.storage.FileRepository;
import com.atm.service.AtmService;
import com.atm.model.Transaction;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Scanner;

public final class MainProgram {
    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);
        Path dataDirectory = args.length > 0 ? Path.of(args[0]) : Path.of(".data");
        FileRepository repository = new FileRepository(dataDirectory);
        seedDemoData(repository);
        AtmService atm = new AtmService(repository, 1_000_000);

        System.out.println("=== Production-Grade ATM ===");
        System.out.println("Demo card: 111111111111  Demo PIN: 1234");
        Scanner scanner = new Scanner(System.in);

        while (true) {
            printMenu(atm.isAuthenticated());
            System.out.print("Choose an option: ");
            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> {
                        if (!atm.isAuthenticated()) {
                            System.out.print("Card number: ");
                            String cardNumber = scanner.nextLine().trim();
                            System.out.print("PIN: ");
                            String pin = scanner.nextLine().trim();
                            atm.authenticate(cardNumber, pin);
                            System.out.println("Authentication successful.");
                        } else {
                            System.out.println("Card is already inserted.");
                        }
                    }
                    case "2" -> {
                        if (!atm.isAuthenticated()) throw new IllegalStateException("Authenticate first");
                        System.out.printf("Balance: %s%n", Money.format(atm.getBalance()));
                    }
                    case "3" -> {
                        if (!atm.isAuthenticated()) throw new IllegalStateException("Authenticate first");
                        System.out.print("Withdrawal amount: ");
                        Transaction transaction = atm.withdraw(Money.parse(scanner.nextLine()));
                        printReceipt(transaction);
                    }
                    case "4" -> {
                        if (!atm.isAuthenticated()) throw new IllegalStateException("Authenticate first");
                        System.out.print("Deposit amount: ");
                        Transaction transaction = atm.deposit(Money.parse(scanner.nextLine()));
                        printReceipt(transaction);
                    }
                    case "5" -> {
                        if (!atm.isAuthenticated()) throw new IllegalStateException("Authenticate first");
                        System.out.print("Target account number: ");
                        long target = Long.parseLong(scanner.nextLine().trim());
                        System.out.print("Transfer amount: ");
                        Transaction transaction = atm.transfer(target, Money.parse(scanner.nextLine()));
                        printReceipt(transaction);
                    }
                    case "6" -> {
                        System.out.println("Session transactions:");
                        for (Transaction transaction : atm.getSessionTransactions()) printReceipt(transaction);
                        if (atm.getSessionTransactions().isEmpty()) System.out.println("None");
                    }
                    case "7" -> {
                        atm.ejectCard();
                        System.out.println("Card ejected.");
                    }
                    case "0" -> {
                        atm.ejectCard();
                        System.out.println("Goodbye.");
                        return;
                    }
                    default -> System.out.println("Invalid option.");
                }
            } catch (Exception exception) {
                System.out.println("Error: " + exception.getMessage());
            }
        }
    }

    private static void seedDemoData(FileRepository repository) throws Exception {
        if (repository.getCard("111111111111") == null) {
            repository.saveAccount(new BankAccount(1001, "Imran", 50_000));
            repository.saveAccount(new BankAccount(1002, "Ali", 30_000));
            String salt = PinCrypto.generateSalt();
            repository.saveCard(new BankCard("111111111111", 1001,
                    PinCrypto.hash("1234", salt), salt));
            String secondSalt = PinCrypto.generateSalt();
            repository.saveCard(new BankCard("222222222222", 1002,
                    PinCrypto.hash("4321", secondSalt), secondSalt));
        }
    }

    private static void printMenu(boolean authenticated) {
        System.out.println("\n1. Insert card and authenticate");
        System.out.println("2. Check balance");
        System.out.println("3. Withdraw");
        System.out.println("4. Deposit");
        System.out.println("5. Transfer");
        System.out.println("6. Show session receipts");
        System.out.println("7. Eject card");
        System.out.println("0. Exit");
        System.out.println(authenticated ? "Status: authenticated" : "Status: no card");
    }

    private static void printReceipt(Transaction transaction) {
        System.out.println("Transaction: " + transaction.type());
        System.out.println("ID: " + transaction.id());
        System.out.println("Amount: " + Money.format(transaction.amountCents()));
        System.out.println("Account: " + transaction.sourceAccount());
        if (transaction.targetAccount() != null)
            System.out.println("Target account: " + transaction.targetAccount());
        System.out.println("Time: " + transaction.timestamp());
    }

    public static final class Money {
        private Money() {}
        public static long parse(String value) {
            if (value == null || value.isBlank()) throw new IllegalArgumentException("Amount is required");
            try {
                String normalized = value.trim().replace("$", "");
                String[] parts = normalized.split("\\.", -1);
                if (parts.length > 2) throw new IllegalArgumentException("Invalid amount");
                long whole = Long.parseLong(parts[0]);
                long cents = parts.length == 1 ? 0 : parseFraction(parts[1]);
                if (whole < 0) throw new IllegalArgumentException("Amount cannot be negative");
                return Math.addExact(Math.multiplyExact(whole, 100), cents);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid amount");
            } catch (ArithmeticException e) {
                throw new IllegalArgumentException("Amount is too large");
            }
        }
        private static long parseFraction(String fraction) {
            if (fraction.length() > 2) throw new IllegalArgumentException("Use at most two decimal places");
            String padded = (fraction + "00").substring(0, 2);
            return Long.parseLong(padded);
        }
        public static String format(long cents) {
            return "$" + (cents / 100) + "." + String.format("%02d", cents % 100);
        }
    }
}
