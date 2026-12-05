package kz.kbtu.walletservice.app;

import kz.kbtu.walletservice.domain.event.TransferCompletedEvent;

public interface TransferEventPublisher {
    void publish(TransferCompletedEvent event);
}
