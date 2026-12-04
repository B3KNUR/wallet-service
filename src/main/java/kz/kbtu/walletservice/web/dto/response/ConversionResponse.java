package kz.kbtu.walletservice.web.dto.response;

import java.math.BigDecimal;

public record ConversionResponse(
        Long walletId,
        String fromCurrency,
        String toCurrency,
        BigDecimal balance,
        BigDecimal rate,
        BigDecimal convertedBalance,
        boolean fallback
) {}
