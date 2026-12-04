package kz.kbtu.walletservice.app.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
        Map<String, BigDecimal> fallbackRates,
        @Valid @NotNull RetrySettings retry,
        @Valid @NotNull CircuitBreakerSettings circuitBreaker
) {

    public record RetrySettings(
            @Positive int maxAttempts,
            @NotNull Duration waitDuration
    ) {}

    public record CircuitBreakerSettings(
            @Positive int slidingWindowSize,
            @Positive int minimumNumberOfCalls,
            @Positive float failureRateThreshold,
            @NotNull Duration waitDurationInOpenState,
            @Positive int permittedCallsInHalfOpenState
    ) {}

    public BigDecimal fallbackRate(String from, String to) {
        if (fallbackRates == null) return null;
        return fallbackRates.get((from + "-" + to).toLowerCase());
    }
}