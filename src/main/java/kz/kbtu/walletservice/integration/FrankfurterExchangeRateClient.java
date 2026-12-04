package kz.kbtu.walletservice.integration;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import kz.kbtu.walletservice.app.ExchangeRateClient;
import kz.kbtu.walletservice.app.config.ExchangeProperties;
import kz.kbtu.walletservice.domain.ExchangeRate;
import kz.kbtu.walletservice.domain.exception.ExchangeRateUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;

import static org.springframework.data.jpa.repository.query.QueryEnhancerFactories.fallback;

@Component
public class FrankfurterExchangeRateClient implements ExchangeRateClient {

    private static final Logger log = LoggerFactory.getLogger(FrankfurterExchangeRateClient.class);
    private final RestClient restClient;
    private final ExchangeProperties props;
    private final Retry retry;
    private final CircuitBreaker circuitBreaker;

    public FrankfurterExchangeRateClient(ExchangeProperties props) {
        this.props = props;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.connectTimeout());
        factory.setReadTimeout(props.readTimeout());

        this.restClient = RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .build();

        RetryConfig retryConfig = RetryConfig.custom()
                .maxAttempts(props.retry().maxAttempts())
                .waitDuration(props.retry().waitDuration())
                .retryExceptions(ResourceAccessException.class, HttpServerErrorException.class)
                .build();
        this.retry = Retry.of("exchangeRates", retryConfig);

        retry.getEventPublisher().onRetry(event ->
                log.warn("Retry attempt {} for exchange API: {}",
                        event.getNumberOfRetryAttempts(), event.getLastThrowable().getMessage()));

        CircuitBreakerConfig breakerConfig = CircuitBreakerConfig.custom()
                .slidingWindowSize(props.circuitBreaker().slidingWindowSize())
                .minimumNumberOfCalls(props.circuitBreaker().minimumNumberOfCalls())
                .failureRateThreshold(props.circuitBreaker().failureRateThreshold())
                .waitDurationInOpenState(props.circuitBreaker().waitDurationInOpenState())
                .permittedNumberOfCallsInHalfOpenState(props.circuitBreaker().permittedCallsInHalfOpenState())
                .recordExceptions(ResourceAccessException.class, HttpServerErrorException.class)
                .build();
        this.circuitBreaker = CircuitBreaker.of("exchangeRates", breakerConfig);

        circuitBreaker.getEventPublisher().onStateTransition(event ->
                log.warn("Exchange API circuit breaker: {}", event.getStateTransition()));
    }

    @Override
    public ExchangeRate getRate(String from, String to) {
        if (from.equalsIgnoreCase(to)) {
            return new ExchangeRate(from, to, BigDecimal.ONE, false);
        }

        try {
            FrankfurterRateResponse response = retry.executeSupplier(
                    () -> circuitBreaker.executeSupplier(
                            () -> callApi(from, to)));
            if (response == null || response.rate() == null) {
                log.warn("Exchange API returned empty rate for {} -> {}, using fallback", from, to);
                return fallback(from, to);
            }
            return new ExchangeRate(from, to, response.rate(), false);
        } catch (CallNotPermittedException ex) {
            log.warn("Circuit breaker is OPEN, using fallback for {} -> {}", from, to);
            return fallback(from, to);
        }
        catch (RestClientException ex) {
            log.warn("Exchange API call failed for {} -> {}: {}. Using fallback", from, to, ex.getMessage());
            return fallback(from, to);
        }
    }

    private FrankfurterRateResponse callApi(String from, String to) {
        return restClient.get()
                .uri("/rate/{from}/{to}", from, to)
                .retrieve()
                .body(FrankfurterRateResponse.class);
    }

    private ExchangeRate fallback(String from, String to) {
        BigDecimal rate = props.fallbackRate(from, to);
        if (rate == null) {
            throw new ExchangeRateUnavailableException(from, to);
        }
        return new ExchangeRate(from, to, rate, true);   // true = взято из fallback
    }
}
