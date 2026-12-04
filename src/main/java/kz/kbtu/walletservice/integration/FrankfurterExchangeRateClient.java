package kz.kbtu.walletservice.integration;

import kz.kbtu.walletservice.app.ExchangeRateClient;
import kz.kbtu.walletservice.app.config.ExchangeProperties;
import kz.kbtu.walletservice.domain.ExchangeRate;
import kz.kbtu.walletservice.domain.exception.ExchangeRateUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;

import static org.springframework.data.jpa.repository.query.QueryEnhancerFactories.fallback;

@Component
public class FrankfurterExchangeRateClient implements ExchangeRateClient {

    private static final Logger log = LoggerFactory.getLogger(FrankfurterExchangeRateClient.class);
    private final RestClient restClient;
    private final ExchangeProperties props;

    public FrankfurterExchangeRateClient(ExchangeProperties props) {
        this.props = props;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.connectTimeout());
        factory.setReadTimeout(props.readTimeout());

        this.restClient = RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .build();
    }

    @Override
    public ExchangeRate getRate(String from, String to) {
        if (from.equalsIgnoreCase(to)) {
            return new ExchangeRate(from, to, BigDecimal.ONE, false);
        }

        try {
            FrankfurterRateResponse response = restClient.get()
                    .uri("/rate/{from}/{to}", from, to)
                    .retrieve()
                    .body(FrankfurterRateResponse.class);
            if (response == null || response.rate() == null) {
                log.warn("Exchange API returned empty rate for {} -> {}, using fallback", from, to);
                return fallback(from, to);
            }
            return new ExchangeRate(from, to, response.rate(), false);
        } catch (RestClientException ex) {
            log.warn("Exchange API call failed for {} -> {}: {}. Using fallback", from, to, ex.getMessage());
            return fallback(from, to);
        }

    }

    private ExchangeRate fallback(String from, String to) {
        BigDecimal rate = props.fallbackRate(from, to);
        if (rate == null) {
            // Ни API, ни запасного курса — честно сообщаем об ошибке (будет 503).
            throw new ExchangeRateUnavailableException(from, to);
        }
        return new ExchangeRate(from, to, rate, true);   // true = взято из fallback
    }
}
