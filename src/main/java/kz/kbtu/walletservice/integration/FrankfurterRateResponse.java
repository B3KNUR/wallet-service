package kz.kbtu.walletservice.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
record FrankfurterRateResponse(
        String date,
        String base,
        String quote,
        BigDecimal rate
) {}
