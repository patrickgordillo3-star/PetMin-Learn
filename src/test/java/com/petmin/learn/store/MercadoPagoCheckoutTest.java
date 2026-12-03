package com.petmin.learn.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mp-checkout-test;DB_CLOSE_DELAY=-1",
        "petmin.catalog.pets.enabled=true",
        "petmin.store.demo-enabled=false"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class MercadoPagoCheckoutTest {
    private static final String REMOTE_ID = "ORDTST01KS5AJ6HTK2HRQ3XJ3C2JCKP9";
    private static final String URL = "https://www.mercadopago.com.pe/checkout/v1/redirect?order_id=" + REMOTE_ID;
    private static final String CHECKOUT = "/api/v1/store/mercadopago/orders";
    private static final String LIBRARY = "/api/v1/mobile/library";
    @Autowired StoreService store;
    @Autowired ObjectMapper json;
    @Autowired MockMvc mvc;
    @MockitoBean MercadoPagoClient provider;

    @Test
    void checkoutShowsTheGuestInstructionsAndTheSandboxEmailField() throws Exception {
        mvc.perform(get("/tienda")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Copiar enlace de prueba")))
                .andExpect(content().string(containsString("Sin cuenta de Mercado Pago → Tarjeta")))
                .andExpect(content().string(containsString("mp-guest-email")));
    }

    @Test
    void grantsAccessOnlyAfterMatchingAccreditedPaymentAndRemovesItAfterRefund() throws Exception {
        when(provider.configured()).thenReturn(true);
        when(provider.create(anyString(), anyString(), any(BigDecimal.class))).thenAnswer(call ->
                remote(call.getArgument(0), "created", "created", "0"));
        var pack = store.publicCatalog().getFirst();
        String payload = json.writeValueAsString(new StoreModels.Checkout(pack.id(), UUID.randomUUID()));
        var response = mvc.perform(post(CHECKOUT).with(jwt().jwt(token -> token.subject("buyer")))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk()).andExpect(jsonPath("$.checkoutUrl").value(URL))
                .andExpect(jsonPath("$.status").value("PENDING")).andReturn();
        String id = json.readTree(response.getResponse().getContentAsString()).path("id").asText();
        String refresh = CHECKOUT + "/" + id + "/refresh";
        mvc.perform(post(CHECKOUT).with(jwt().jwt(token -> token.subject("buyer")))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(jsonPath("$.id").value(id));
        verify(provider, times(1)).create(anyString(), anyString(), any(BigDecimal.class));
        mvc.perform(post(refresh).with(jwt().jwt(token -> token.subject("other")))).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/store/orders/" + id + "/demo-confirm").with(jwt().jwt(token -> token.subject("buyer")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"approved\":true}")).andExpect(status().isForbidden());
        when(provider.fetch(REMOTE_ID)).thenReturn(remote(id, "processed", "accredited", "1"));
        mvc.perform(post(refresh).with(jwt().jwt(token -> token.subject("buyer"))))
                .andExpect(jsonPath("$.status").value("PENDING"));
        mvc.perform(get(LIBRARY).with(jwt().jwt(token -> token.subject("buyer")))).andExpect(jsonPath("$.length()").value(0));
        when(provider.fetch(REMOTE_ID)).thenReturn(remote(id, "processed", "accredited", "10.00"));
        mvc.perform(post(refresh).with(jwt().jwt(token -> token.subject("buyer"))))
                .andExpect(jsonPath("$.status").value("APPROVED"));
        mvc.perform(get(LIBRARY).with(jwt().jwt(token -> token.subject("buyer")))).andExpect(jsonPath("$[0].remaining").value(150));
        mvc.perform(get("/api/v1/mobile/progress").with(jwt().jwt(token -> token.subject("buyer"))))
                .andExpect(jsonPath("$.available").value(195));
        mvc.perform(get(LIBRARY).with(jwt().jwt(token -> token.subject("other")))).andExpect(jsonPath("$.length()").value(0));
        when(provider.fetch(REMOTE_ID)).thenReturn(remote(id, "refunded", "refunded", "0"));
        mvc.perform(post(refresh).with(jwt().jwt(token -> token.subject("buyer"))))
                .andExpect(jsonPath("$.status").value("REVOKED"));
        mvc.perform(get(LIBRARY).with(jwt().jwt(token -> token.subject("buyer")))).andExpect(jsonPath("$.length()").value(0));
    }

    private MercadoPagoClient.Order remote(String reference, String status, String detail, String paid) {
        return new MercadoPagoClient.Order(REMOTE_ID, reference, "PEN", new BigDecimal("10.00"),
                new BigDecimal(paid), status, detail, URL);
    }
}
