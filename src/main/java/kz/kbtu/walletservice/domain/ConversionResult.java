package kz.kbtu.walletservice.domain;

import java.math.BigDecimal;

public record ConversionResult(
        Wallet wallet,
        ExchangeRate rate,
        BigDecimal convertedBalance
) {}
