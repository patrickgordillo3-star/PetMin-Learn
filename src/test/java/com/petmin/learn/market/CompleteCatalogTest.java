package com.petmin.learn.market;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petmin.learn.entity.*;
import com.petmin.learn.repository.*;
import com.petmin.learn.store.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties={"petmin.catalog.import-enabled=true","petmin.catalog.demo-price=25.00","petmin.store.demo-enabled=true","spring.datasource.url=jdbc:h2:mem:complete-catalog-tests;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("test") @AutoConfigureMockMvc @Transactional
class CompleteCatalogTest {
 @Autowired CompleteCatalogImporter importer;@Autowired PreguntaRepository bank;@Autowired StoreService store;
 @Autowired StorePackageRepository packages;@Autowired TemaRepository topics;@Autowired ObjectMapper json;
 @Autowired MarcaInicializacionRepository markers;@Autowired MobileGameService game;@Autowired MockMvc mvc;
 @Test void allElevenTopicsHaveExactly150AndTheOriginal45ArePreserved()throws Exception{
  assertEquals(1650,bank.count());assertEquals(45,bank.findAll().stream().filter(q->q.getId()<=45).count());
  assertEquals(11,topics.count());assertEquals(11,store.publicCatalog().size());
  for(var topic:topics.findAll()){
   var rows=bank.findByEstadoOrderByTemaNombreAscIdAsc(EstadoPregunta.APROBADA).stream().filter(q->q.getTema().getId().equals(topic.getId())).toList();
   assertEquals(150,rows.size(),topic.getNombre());assertTrue(rows.stream().allMatch(q->q.getSubtema()!=null&&q.getSubtema().getTema().getId().equals(topic.getId())));
  }
  for(var pack:packages.findAll()){
   var rows=json.readValue(pack.getQuestionsJson(),new TypeReference<List<StoreModels.Question>>(){});assertEquals(150,rows.size());
   assertEquals(150,rows.stream().map(q->QuestionOrder.fingerprint(q.prompt())).distinct().count());
   for(var q:rows){assertEquals(4,q.options().stream().map(String::toLowerCase).distinct().count());assertTrue(q.correctAnswer()>=0&&q.correctAnswer()<4);}
  }
 }
 @Test void importingAgainDoesNotDuplicateBankPackagesOrChangeExistingPurchaseSnapshots()throws Exception{
  String uid="completion-owner";var legacy=store.createPackage("Histórico","Snapshot anterior",new BigDecimal("25.00"),"PEN",bank.findAll().stream().limit(5).map(Pregunta::getId).toList());
  var order=store.checkout(uid,new StoreModels.Checkout(legacy.getId(),UUID.randomUUID()));store.reviewDemo("test-admin",order.id(),true);
  String original=legacy.getQuestionsJson();long count=bank.count(),packCount=packages.count();
  markers.deleteById(CompleteCatalogImporter.VERSION);markers.flush();importer.run(new DefaultApplicationArguments());
  assertEquals(count,bank.count());assertEquals(packCount,packages.count());assertEquals(original,packages.findById(legacy.getId()).orElseThrow().getQuestionsJson());
  assertEquals(1,store.owned(uid).size());assertEquals(11,store.publicCatalog().size());
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->store.checkoutPublished("new-owner",new StoreModels.Checkout(legacy.getId(),UUID.randomUUID())));
 }
 @Test void everySourceEntryHasOneCorrectAlternativeAndArithmeticIsRecomputedIndependently()throws Exception{
  var definitions=importer.definitions();assertEquals(1650,definitions.size());
  for(var q:definitions){
   CatalogPublisher.validate(q);assertEquals(1,q.options().stream().filter(q.answer()::equals).count());
   if(Set.of("addition","subtraction","multiplication","division").contains(q.skill())){
    int a=q.evidence().get("a").asInt(),b=q.evidence().get("b").asInt();
    int expected=switch(q.skill()){case "addition"->Math.addExact(a,b);case "subtraction"->Math.subtractExact(a,b);case "multiplication"->java.util.stream.IntStream.range(0,b).map(i->a).sum();default->{assertEquals(0,Math.floorMod(a,b));yield Math.floorDiv(a,b);}};
    assertEquals(Integer.toString(expected),q.answer());
   }
   if(q.skill().equals("reading")){String text=q.evidence().get("text").asText();assertTrue(q.prompt().startsWith(text));assertTrue(text.toLowerCase().contains(q.evidence().get("word").asText()));}
  }
 }
 @Test void catalogDetailsExposeOnlyCountsAndPrivateLibraryRequiresTheOwnersSession()throws Exception{
  var pack=store.publicCatalog().getFirst();
  mvc.perform(get("/api/v1/public/catalog")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(11)).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("correctAnswer"))));
  mvc.perform(get("/api/v1/public/catalog/"+pack.id())).andExpect(status().isOk()).andExpect(jsonPath("$.pack.questionCount").value(150)).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("options"))));
  assertEquals(150,store.publicDetail(pack.id()).subtopics().values().stream().mapToLong(Long::longValue).sum());
  mvc.perform(get("/api/v1/mobile/library")).andExpect(status().isUnauthorized());
  String uid="library-completion-owner";var order=store.checkoutPublished(uid,new StoreModels.Checkout(pack.id(),UUID.randomUUID()));store.reviewDemo("test-admin",order.id(),true);
  assertEquals(1,game.library(uid).size());assertTrue(game.library("different-completion-owner").isEmpty());
 }
 @Test void userPanelContainsTheFourSectionsAndAllLocalAssetsArePublic()throws Exception{
  mvc.perform(get("/tienda")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Mi biblioteca"))).andExpect(content().string(org.hamcrest.Matchers.containsString("Mi progreso"))).andExpect(content().string(org.hamcrest.Matchers.containsString("Explorar cursos")));
  mvc.perform(get("/shop/panel.css")).andExpect(status().isOk());
  mvc.perform(get("/shop/petmin-logo.png")).andExpect(status().isOk());
 }
 @Test void adminReviewUnlocksThePublishedPackageOnlyForItsOwner()throws Exception{
  var pack=store.publicCatalog().getFirst();
  String owner="review-customer";
  String other="another-customer";
  String ordersPath="/api/v1/store/orders";
  String libraryPath="/api/v1/mobile/library";
  var customer=jwt().jwt(token->token.subject(owner));
  var outsider=jwt().jwt(token->token.subject(other));
  var administrator=user("order-reviewer").roles("ADMIN");
  var request=new StoreModels.Checkout(pack.id(),UUID.randomUUID());
  var created=mvc.perform(post(ordersPath).with(customer).contentType("application/json").content(json.writeValueAsString(request)))
    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING")).andReturn();
  String id=json.readTree(created.getResponse().getContentAsString()).get("id").asText();
  String review="/admin/ordenes/"+id+"/revisar";
  mvc.perform(post(ordersPath).with(customer).contentType("application/json")
    .content(json.writeValueAsString(new StoreModels.Checkout(pack.id(),UUID.randomUUID()))))
    .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
  mvc.perform(get(ordersPath).with(customer)).andExpect(jsonPath("$[0].id").value(id));
  mvc.perform(get(ordersPath).with(outsider)).andExpect(jsonPath("$.length()").value(0));
  mvc.perform(get(libraryPath).with(customer)).andExpect(jsonPath("$.length()").value(0));
  mvc.perform(post(ordersPath+"/"+id+"/demo-confirm").with(customer)).andExpect(status().isForbidden());
  mvc.perform(post(review).with(administrator).param("aprobar","true")).andExpect(status().isForbidden());
  mvc.perform(post(review).with(user("customer").roles("USER")).with(csrf()).param("aprobar","true")).andExpect(status().isForbidden());
  mvc.perform(get("/admin/ordenes").with(administrator)).andExpect(status().isOk())
    .andExpect(content().string(org.hamcrest.Matchers.containsString(id)));
  mvc.perform(post(review).with(administrator).with(csrf()).param("aprobar","true")).andExpect(redirectedUrl("/admin/ordenes"));
  mvc.perform(post(review).with(user("second-reviewer").roles("ADMIN")).with(csrf()).param("aprobar","true"))
    .andExpect(redirectedUrl("/admin/ordenes"));
  mvc.perform(get(ordersPath).with(customer)).andExpect(jsonPath("$[0].status").value("APPROVED"));
  mvc.perform(get(libraryPath).with(customer)).andExpect(jsonPath("$[0].pack.questionCount").value(150));
  mvc.perform(get(libraryPath).with(outsider)).andExpect(jsonPath("$.length()").value(0));
  mvc.perform(get("/admin/ordenes").param("pendientes","false").with(administrator)).andExpect(status().isOk())
    .andExpect(content().string(org.hamcrest.Matchers.containsString("order-reviewer")))
    .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("second-reviewer"))));
  mvc.perform(get("/admin").with(administrator)).andExpect(status().isOk())
    .andExpect(model().attribute("tiendaMetricas",new StoreAdminMetrics.Snapshot(11,0,1,1)));
 }
}
