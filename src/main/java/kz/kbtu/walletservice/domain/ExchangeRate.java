package kz.kbtu.walletservice.domain;

import java.math.BigDecimal;

public record ExchangeRate(
        String from,
        String to,
        BigDecimal rate,
        boolean fallback
) {}
