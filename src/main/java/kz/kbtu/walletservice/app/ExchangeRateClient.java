package kz.kbtu.walletservice.app;

import kz.kbtu.walletservice.domain.ExchangeRate;

public interface ExchangeRateClient {
    ExchangeRate getRate(String from, String to);
}