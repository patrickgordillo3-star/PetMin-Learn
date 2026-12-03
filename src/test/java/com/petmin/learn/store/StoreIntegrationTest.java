package com.petmin.learn.store;
import com.petmin.learn.repository.PreguntaRepository;
import com.fasterxml.jackson.databind.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(properties="petmin.store.demo-enabled=true") @ActiveProfiles("test") @AutoConfigureMockMvc @Transactional
class StoreIntegrationTest {
 @Autowired MockMvc mvc; @Autowired StoreService store; @Autowired StorePackageRepository packages; @Autowired PurchaseOrderRepository orders; @Autowired PreguntaRepository questions; @Autowired ObjectMapper json;
 private Long pack(){
  store.createPackage("Paquete de prueba","Solo pruebas automatizadas",new BigDecimal("10.00"),"PEN",questions.findByEstadoOrderByTemaNombreAscIdAsc(com.petmin.learn.entity.EstadoPregunta.APROBADA).stream().limit(5).map(com.petmin.learn.entity.Pregunta::getId).toList());
  return packages.findAll().getLast().getId();
 }
 @Test void anonymousCannotDownloadPurchasedQuestions()throws Exception{mvc.perform(get("/api/v1/mobile/quiz")).andExpect(status().isUnauthorized());}
 @Test void approvedDemoPurchaseUnlocksOnlyItsOwnerAndIsIdempotent()throws Exception{
  Long id=pack(); UUID request=UUID.randomUUID();
  var first=store.checkout("test-owner",new StoreModels.Checkout(id,request));
  assertEquals(first.id(),store.checkout("test-owner",new StoreModels.Checkout(id,request)).id());
  assertEquals("PENDING",first.status());assertThrows(org.springframework.web.server.ResponseStatusException.class,()->store.quiz("test-owner"));
  store.reviewDemo("test-admin",first.id(),true); store.reviewDemo("test-admin",first.id(),true);
  assertEquals(5,store.quiz("test-owner").size());assertEquals(1,store.owned("test-owner").size());
  mvc.perform(get("/api/v1/mobile/quiz").with(jwt().jwt(j->j.subject("test-owner")))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(5));
  mvc.perform(get("/api/v1/mobile/quiz").with(jwt().jwt(j->j.subject("different-owner")))).andExpect(status().isOk());
  mvc.perform(post("/api/v1/store/orders/"+first.id()+"/demo-confirm").with(jwt().jwt(j->j.subject("different-owner"))).contentType("application/json").content("{\"approved\":true}")).andExpect(status().isForbidden());
  assertThrows(IllegalArgumentException.class,()->store.reviewDemo("test-admin",first.id(),false));
 }
 @Test void declinedPaymentNeverGrantsAccess(){
  var order=store.checkout("test-owner",new StoreModels.Checkout(pack(),UUID.randomUUID()));
  store.reviewDemo("test-admin",order.id(),false);
  assertTrue(store.owned("test-owner").isEmpty());
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->store.quiz("test-owner"));
 }
 @Test void productionModeDoesNotAcceptTestPurchases(){
  var order=store.checkout("test-owner",new StoreModels.Checkout(pack(),UUID.randomUUID()));store.reviewDemo("test-admin",order.id(),true);
  var disabled=new StoreService(packages,orders,questions,json,false);
  assertTrue(disabled.owned("test-owner").isEmpty());
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->disabled.quiz("test-owner"));
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->disabled.reviewDemo("test-admin",order.id(),true));
 }
 @Test void catalogDoesNotExposeAnswersAndAdminRequiresItsRole()throws Exception{
  pack();mvc.perform(get("/api/v1/public/catalog")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("correctAnswer"))));
  mvc.perform(get("/admin/paquetes")).andExpect(status().is3xxRedirection());
  mvc.perform(get("/admin/paquetes").with(user("customer").roles("USER"))).andExpect(status().isForbidden());
  mvc.perform(get("/paquetes").with(user("customer").roles("USER"))).andExpect(status().isForbidden());
  mvc.perform(post("/admin/paquetes").with(user("admin").roles("ADMIN"))).andExpect(status().isForbidden());
  mvc.perform(get("/admin/paquetes").with(user("admin").roles("ADMIN"))).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("_csrf")));
 }
 @Test void snapshotsPreserveContentAfterTheBankChanges(){
  Long id=pack();var order=store.checkout("test-owner",new StoreModels.Checkout(id,UUID.randomUUID()));store.reviewDemo("test-admin",order.id(),true);
  var before=store.quiz("test-owner");var old=before.getFirst();var question=questions.findById(old.id()).orElseThrow();
  question.actualizar(question.getTema(),"Cambio posterior de prueba",question.getAlternativaA(),question.getAlternativaB(),question.getAlternativaC(),question.getAlternativaD(),question.getRespuestaCorrecta(),question.getExplicacion(),question.getDificultad());
  questions.saveAndFlush(question);
  assertEquals(old.prompt(),store.quiz("test-owner").stream().filter(q->q.id()==old.id()).findFirst().orElseThrow().prompt());
 }
}
