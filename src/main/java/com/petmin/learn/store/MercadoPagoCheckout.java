package com.petmin.learn.store;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
class MercadoPagoCheckout {
    static final String MODE = "MP_TEST";
    private final MercadoPagoClient provider;
    private final StorePackageRepository packages;
    private final PurchaseOrderRepository orders;
    private final TransactionTemplate transaction;

    MercadoPagoCheckout(MercadoPagoClient provider, StorePackageRepository packages, PurchaseOrderRepository orders,
                        TransactionTemplate transaction) {
        this.provider = provider;
        this.packages = packages;
        this.orders = orders;
        this.transaction = transaction;
    }

    record CheckoutOrder(String id, Long packageId, String status, String checkoutUrl) {}
    private record Draft(String id, String title, BigDecimal amount, String currency, CheckoutOrder checkout) {}

    boolean configured() {
        return provider.configured();
    }

    CheckoutOrder start(String uid, StoreModels.Checkout request) {
        if (!configured()) throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Mercado Pago de prueba no está configurado.");
        Draft draft = transaction.execute(ignored -> prepare(uid, request));
        if (draft.checkout() != null) return draft.checkout();

        var remote = provider.create(draft.id(), draft.title(), draft.amount());
        if (!remote.reference().equals(draft.id()) || !remote.currency().equals(draft.currency()) ||
                remote.amount().compareTo(draft.amount()) != 0 || !MercadoPagoClient.isCheckoutUrl(remote.checkoutUrl())) {
            throw mismatch();
        }
        return transaction.execute(ignored -> {
            var order = lockOwned(uid, draft.id());
            order.attachProviderOrder(remote.id(), remote.checkoutUrl());
            apply(order, remote);
            return view(order);
        });
    }

    CheckoutOrder refresh(String uid, String id) {
        var order = orders.findByIdAndFirebaseUid(id, uid).filter(it -> MODE.equals(it.getMode()))
                .orElseThrow(MercadoPagoCheckout::notFound);
        if (order.providerOrderId() == null) return view(order);
        var remote = provider.fetch(order.providerOrderId());
        return transaction.execute(ignored -> {
            var current = lockOwned(uid, id);
            apply(current, remote);
            return view(current);
        });
    }

    void receive(String providerId) {
        var remote = provider.fetch(providerId);
        transaction.executeWithoutResult(ignored ->
                orders.lockByProviderOrderId(providerId).filter(order -> MODE.equals(order.getMode()))
                        .ifPresent(order -> apply(order, remote)));
    }

    private Draft prepare(String uid, StoreModels.Checkout request) {
        var pack = packages.lockById(request.packageId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Paquete no encontrado."));
        if (pack.getQuestionCount() != 150 || pack.getCourse() == null || pack.getTopic() == null || !"PEN".equals(pack.getCurrency())) {
            throw new ResponseStatusException(CONFLICT, "Este paquete no está disponible para Checkout Pro de Perú.");
        }
        String requestId = request.requestId().toString();
        var existing = orders.findByFirebaseUidAndRequestId(uid, requestId);
        if (existing.isPresent()) {
            var order = existing.get();
            if (!MODE.equals(order.getMode()) || !order.getPack().getId().equals(pack.getId())) {
                throw new ResponseStatusException(CONFLICT, "El identificador ya corresponde a otra compra.");
            }
            return draft(order);
        }
        if (orders.findFirstByFirebaseUidAndPackIdAndModeAndStatusOrderByCreatedAtDesc(uid, pack.getId(), MODE, "APPROVED").isPresent()) {
            throw new ResponseStatusException(CONFLICT, "El paquete ya está habilitado para tu cuenta.");
        }
        var pending = orders.findFirstByFirebaseUidAndPackIdAndModeAndStatusOrderByCreatedAtDesc(uid, pack.getId(), MODE, "PENDING")
                .orElseGet(() -> orders.save(new PurchaseOrder(UUID.randomUUID().toString(), uid, requestId, pack, MODE)));
        return draft(pending);
    }

    private PurchaseOrder lockOwned(String uid, String id) {
        return orders.lockOwned(id, uid).filter(order -> MODE.equals(order.getMode())).orElseThrow(MercadoPagoCheckout::notFound);
    }

    private static void apply(PurchaseOrder order, MercadoPagoClient.Order remote) {
        if (!Objects.equals(order.providerOrderId(), remote.id()) || !order.getId().equals(remote.reference()) ||
                !order.getCurrency().equals(remote.currency()) || order.getAmount().compareTo(remote.amount()) != 0) {
            throw mismatch();
        }
        order.markProviderCheck();
        if ("processed".equals(remote.status()) && "accredited".equals(remote.detail()) &&
                order.getAmount().compareTo(remote.paid()) == 0) {
            order.recordProviderStatus("APPROVED");
        } else if ("refunded".equals(remote.status()) || "charged_back".equals(remote.status())) {
            order.recordProviderStatus("REVOKED");
        } else if ("expired".equals(remote.status()) || "canceled".equals(remote.status()) || "failed".equals(remote.status())) {
            order.recordProviderStatus("DECLINED");
        }
    }

    private static Draft draft(PurchaseOrder order) {
        var ready = order.providerOrderId() == null ? null : view(order);
        return new Draft(order.getId(), order.getPack().getName(), order.getAmount(), order.getCurrency(), ready);
    }

    private static CheckoutOrder view(PurchaseOrder order) {
        return new CheckoutOrder(order.getId(), order.getPack().getId(), order.getStatus(),
                "PENDING".equals(order.getStatus()) ? order.checkoutUrl() : null);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(NOT_FOUND, "Orden no encontrada.");
    }

    private static ResponseStatusException mismatch() {
        return new ResponseStatusException(BAD_GATEWAY, "La orden de Mercado Pago no coincide con la compra.");
    }
}
