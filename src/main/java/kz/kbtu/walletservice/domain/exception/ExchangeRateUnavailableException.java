package kz.kbtu.walletservice.domain.exception;

public class ExchangeRateUnavailableException extends RuntimeException {
    public ExchangeRateUnavailableException(String from, String to) {
        super("Exchange rate " + from + " -> " + to + " is unavailable");
    }
}
