package kz.kbtu.walletservice.domain.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransferCompletedEvent(
        UUID eventId,
        Long fromWalletId,
        Long toWalletId,
        BigDecimal amount,
        BigDecimal fee,
        String currency,
        Instant occurredAt
) {}