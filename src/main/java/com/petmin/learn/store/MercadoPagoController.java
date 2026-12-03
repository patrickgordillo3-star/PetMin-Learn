package com.petmin.learn.store;

import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
class MercadoPagoController {
    private final MercadoPagoCheckout checkout;
    private final StoreService store;
    private final String webhookSecret;

    MercadoPagoController(MercadoPagoCheckout checkout, StoreService store, @Value("${petmin.store.mp-webhook-secret:}") String webhookSecret) {
        this.checkout = checkout;
        this.store = store;
        this.webhookSecret = webhookSecret;
    }

    @PostMapping("/store/mercadopago/orders")
    MercadoPagoCheckout.CheckoutOrder create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody StoreModels.Checkout order) {
        if (store.demoEnabled()) throw new ResponseStatusException(HttpStatus.CONFLICT, "La tienda está usando la simulación con revisión del administrador.");
        return checkout.start(jwt.getSubject(), order);
    }

    @PostMapping("/store/mercadopago/orders/{id}/refresh")
    MercadoPagoCheckout.CheckoutOrder refresh(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return checkout.refresh(jwt.getSubject(), id);
    }

    @PostMapping("/payments/mercadopago/webhook")
    @ResponseStatus(HttpStatus.OK)
    void webhook(@RequestParam(value = "data.id", required = false) String id,
                 @RequestHeader(value = "x-request-id", defaultValue = "") String requestId,
                 @RequestHeader(value = "x-signature", defaultValue = "") String signature) {
        if (webhookSecret.isBlank()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!MercadoPagoClient.isTestOrder(id) || !validSignature(id, requestId, signature)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        checkout.receive(id);
    }

    private boolean validSignature(String id, String requestId, String signature) {
        if (requestId.isBlank()) return false;
        String timestamp = "";
        String hash = "";
        for (String part : signature.split(",")) {
            var pair = part.strip().split("=", 2);
            if (pair.length == 2 && pair[0].equals("ts")) timestamp = pair[1];
            if (pair.length == 2 && pair[0].equals("v1")) hash = pair[1];
        }
        if (!timestamp.matches("[0-9]{10,16}") || !hash.matches("[A-Fa-f0-9]{64}")) return false;
        String message = "id:" + id.toLowerCase(Locale.ROOT) + ";request-id:" + requestId + ";ts:" + timestamp + ";";
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return MessageDigest.isEqual(mac.doFinal(message.getBytes(StandardCharsets.UTF_8)), HexFormat.of().parseHex(hash));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("No se pudo comprobar la firma de Mercado Pago.", exception);
        }
    }
}
