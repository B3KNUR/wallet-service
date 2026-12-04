package kz.kbtu.walletservice.integration;

import kz.kbtu.walletservice.app.config.ExchangeProperties;
import kz.kbtu.walletservice.domain.ExchangeRate;
import kz.kbtu.walletservice.domain.exception.ExchangeRateUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

public class FrankfurterExchangeRateClientTest {

    private FrankfurterExchangeRateClient client;

    @BeforeEach
    void setUp() {
        ExchangeProperties props = new ExchangeProperties(
                "http://localhost:1",
                Duration.ofMillis(500),
                Duration.ofMillis(500),
                Map.of("kzt-usd", new BigDecimal("0.0022")),
                new ExchangeProperties.RetrySettings(2, Duration.ofMillis(10)),
                new ExchangeProperties.CircuitBreakerSettings(10, 10, 50, Duration.ofSeconds(30), 1)
                );
        client = new FrankfurterExchangeRateClient(props);
    }

    @Test
    void getRate_returnsFallbackRate_whenApiIsUnavailable() {
        ExchangeRate rate = client.getRate("KZT", "USD");

        assertThat(rate.rate()).isEqualByComparingTo("0.0022");
        assertThat(rate.fallback()).isTrue();
    }

    @Test
    void getRate_throws_whenApiIsUnavailableAndNoFallbackRate() {
        assertThatThrownBy(() -> client.getRate("KZT", "EUR"))
                .isInstanceOf(ExchangeRateUnavailableException.class)
                .hasMessageContaining("KZT -> EUR");
    }

    @Test
    void getRate_returnsOne_forSameCurrency() {
        ExchangeRate rate = client.getRate("KZT", "KZT");

        assertThat(rate.rate()).isEqualByComparingTo("1");
        assertThat(rate.fallback()).isFalse();

    }
}










