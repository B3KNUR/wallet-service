package kz.kbtu.walletservice.app.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

@Validated
@ConfigurationProperties(prefix = "exchange")
public record ExchangeProperties(
        @NotBlank String baseUrl,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout,
        Map<String, BigDecimal> fallbackRates
) {

    public BigDecimal fallbackRate(String from, String to) {
        if (fallbackRates == null) return null;
        return fallbackRates.get((from + "-" + to).toLowerCase());
    }
}