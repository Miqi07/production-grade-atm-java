package com.atm.model;

import java.time.Instant;
import java.util.UUID;

public record Transaction(
        String id,
        String type,
        long sourceAccount,
        Long targetAccount,
        long amountCents,
        Instant timestamp,
        boolean success,
        String reason
) {
    public static Transaction success(String type, long source, Long target, long amount) {
        return new Transaction(UUID.randomUUID().toString(), type, source, target, amount,
                Instant.now(), true, null);
    }

    public static Transaction failed(String type, long source, Long target, long amount, String reason) {
        return new Transaction(UUID.randomUUID().toString(), type, source, target, amount,
                Instant.now(), false, reason);
    }
}
