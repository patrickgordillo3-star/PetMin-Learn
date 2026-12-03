package com.petmin.learn.store;

import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Component
@EnableScheduling
@Profile("!migrate-h2")
class MercadoPagoReconciliation {
    private static final Logger log = LoggerFactory.getLogger(MercadoPagoReconciliation.class);
    private final MercadoPagoCheckout checkout;
    private final PurchaseOrderRepository orders;
    private final TransactionTemplate transaction;

    MercadoPagoReconciliation(MercadoPagoCheckout checkout, PurchaseOrderRepository orders, TransactionTemplate transaction) {
        this.checkout = checkout;
        this.orders = orders;
        this.transaction = transaction;
    }

    @Scheduled(fixedDelay = 30000, initialDelay = 30000)
    void checkPendingOrders() {
        if (!checkout.configured()) return;
        for (var id : orders.pendingProviderOrders(Instant.now().minus(Duration.ofHours(2)), PageRequest.of(0, 10))) {
            try {
                checkout.receive(id);
            } catch (ResponseStatusException unavailable) {
                log.warn("No se pudo consultar una orden de sandbox. Estado HTTP {}.", unavailable.getStatusCode().value());
                transaction.executeWithoutResult(ignored -> orders.lockByProviderOrderId(id).ifPresent(PurchaseOrder::markProviderCheck));
            }
        }
    }
}
