package com.atm;

import com.atm.model.BankAccount;
import com.atm.model.BankCard;
import com.atm.security.PinCrypto;
import com.atm.service.AtmService;
import com.atm.storage.FileRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class AtmServiceTest {
    private static int failures;

    public static void main(String[] args) throws Exception {
        testDepositWithdrawAndTransfer();
        testDailyLimit();
        testPinLock();
        testPersistence();
        if (failures > 0) throw new AssertionError(failures + " test(s) failed");
        System.out.println("All ATM tests passed.");
    }

    private static void testDepositWithdrawAndTransfer() throws Exception {
        Fixture fixture = fixture();
        check(fixture.atm.authenticate("111111111111", "1234"), "PIN authentication");
        check(fixture.atm.getBalance() == 50_000, "initial balance");
        fixture.atm.deposit(20_000);
        check(fixture.atm.getBalance() == 70_000, "deposit");
        fixture.atm.withdraw(10_000);
        check(fixture.atm.getBalance() == 60_000, "withdrawal");
        fixture.atm.transfer(1002, 5_000);
        check(fixture.atm.getBalance() == 55_000, "transfer");
        check(fixture.repository.getAccount(1002).getBalanceCents() == 35_000, "target transfer balance");
    }

    private static void testDailyLimit() throws Exception {
        Fixture fixture = fixture();
        fixture.atm.authenticate("111111111111", "1234");
        fixture.atm.deposit(500_000);
        for (int index = 0; index < 10; index++) fixture.atm.withdraw(50_000);
        try {
            fixture.atm.withdraw(1);
            check(false, "daily limit should reject over-limit withdrawal");
        } catch (IllegalArgumentException expected) {
            check(true, "daily limit should reject over-limit withdrawal");
        }
    }

    private static void testPinLock() throws Exception {
        Fixture fixture = fixture();
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                fixture.atm.authenticate("111111111111", "0000");
            } catch (IllegalArgumentException expected) {
                // expected
            }
        }
        try {
            fixture.atm.authenticate("111111111111", "1234");
            check(false, "blocked card should remain blocked");
        } catch (IllegalArgumentException expected) {
            check(true, "blocked card should remain blocked");
        }
    }

    private static void testPersistence() throws Exception {
        Path directory = Files.createTempDirectory("atm-persistence");
        FileRepository first = new FileRepository(directory);
        first.saveAccount(new BankAccount(9001, "Persisted", 12_345));
        FileRepository second = new FileRepository(directory);
        check(second.getAccount(9001).getBalanceCents() == 12_345, "account persistence");
    }

    private static Fixture fixture() throws Exception {
        Path directory = Files.createTempDirectory("atm-test");
        FileRepository repository = new FileRepository(directory);
        repository.saveAccount(new BankAccount(1001, "Imran", 50_000));
        repository.saveAccount(new BankAccount(1002, "Ali", 30_000));
        String salt = PinCrypto.generateSalt();
        repository.saveCard(new BankCard("111111111111", 1001,
                PinCrypto.hash("1234", salt), salt));
        return new Fixture(repository, new AtmService(repository, 1_000_000));
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            failures++;
            System.err.println("FAIL: " + name);
        } else {
            System.out.println("PASS: " + name);
        }
    }

    private record Fixture(FileRepository repository, AtmService atm) {}
}
