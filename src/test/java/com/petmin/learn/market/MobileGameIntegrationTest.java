package com.petmin.learn.market;
import com.petmin.learn.entity.*;
import com.petmin.learn.repository.*;
import com.petmin.learn.store.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties="petmin.store.demo-enabled=true") @ActiveProfiles("test") @AutoConfigureMockMvc @Transactional
class MobileGameIntegrationTest {
 @Autowired MobileGameService game; @Autowired MockMvc mvc; @Autowired StoreService store;
 @Autowired StorePackageRepository packages;@Autowired AsignaturaRepository courses;@Autowired TemaRepository topics;
 @Autowired SubtemaRepository subtopics;@Autowired PreguntaRepository bank;@Autowired ContentService content;
 private String uid(){return "market-test-"+UUID.randomUUID();}
 @Test void fortyFiveFreeQuestionsDoNotRequirePurchaseAndDownloadsDoNotConsume(){
  String uid=uid();assertEquals(45,game.progress(uid).freeRemaining());
  var first=game.quiz(uid,"free",false);assertEquals(5,first.size());
  assertEquals(first,game.quiz(uid,"free",false));assertEquals(0,game.progress(uid).used());
  assertEquals(45,game.progress(uid).freeRemaining());
 }
 @Test void wrongAnswerIsUsedOnceButCanBeCorrectedInItsExistingQuiz(){
  String uid=uid();var q=game.quiz(uid,"free",false).getFirst();
  assertFalse(game.answer(uid,q.attemptId(),q.id(),(q.correctAnswer()+1)%4).correct());
  assertEquals(1,game.progress(uid).used());assertEquals(44,game.progress(uid).freeRemaining());
  assertTrue(game.answer(uid,q.attemptId(),q.id(),q.correctAnswer()).correct());
  assertTrue(game.answer(uid,q.attemptId(),q.id(),q.correctAnswer()).correct());
  assertEquals(1,game.progress(uid).used());
  var next=game.quiz(uid,"free",true);assertTrue(next.stream().noneMatch(v->v.id()==q.id()));
 }
 @Test void freeQuestionsAreExhaustedAcrossNineQuizzesWithoutRepeats(){
  String uid=uid();Set<Long> seen=new HashSet<>();Integer previous=null;
  for(int round=0;round<9;round++)for(var q:game.quiz(uid,"free",false)){
   assertTrue(seen.add(q.id()));assertEquals(4,new HashSet<>(q.options()).size());assertNotEquals(previous,q.correctAnswer());previous=q.correctAnswer();game.answer(uid,q.attemptId(),q.id(),q.correctAnswer());
  }
  assertEquals(45,seen.size());assertEquals(0,game.progress(uid).freeRemaining());
  var error=assertThrows(ResponseStatusException.class,()->game.quiz(uid,"free",false));assertEquals(409,error.getStatusCode().value());
  assertEquals(45,game.progress(uid).used());
 }
 @Test void anotherAccountCannotAnswerOrReadAnOwnersQuiz()throws Exception{
  String owner=uid();var q=game.quiz(owner,"free",false).getFirst();
  assertEquals(404,assertThrows(ResponseStatusException.class,()->game.answer(uid(),q.attemptId(),q.id(),q.correctAnswer())).getStatusCode().value());
  mvc.perform(get("/api/v1/mobile/progress")).andExpect(status().isUnauthorized());
  mvc.perform(post("/api/v1/mobile/answers").contentType("application/json").content("{}" )).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/v1/mobile/progress").with(jwt().jwt(j->j.subject(owner)))).andExpect(status().isOk()).andExpect(jsonPath("$.freeTotal").value(45));
 }
 @Test void malformedAndUnrelatedAnswersDoNotConsume(){
  String uid=uid();var q=game.quiz(uid,"free",false).getFirst();
  assertThrows(ResponseStatusException.class,()->game.answer(uid,q.attemptId(),q.id(),4));
  assertThrows(ResponseStatusException.class,()->game.answer(uid,q.attemptId(),Long.MAX_VALUE,0));
  assertEquals(0,game.progress(uid).used());
 }
 @Test void onlyACompletedFreeQuizCanReserveItsOpeningOnce(){
  String uid=uid();var free=game.quiz(uid,"free",false);String id=free.getFirst().attemptId();
  assertThrows(ResponseStatusException.class,()->game.claimFreeOpening(uid,id));
  for(var q:free)game.answer(uid,id,q.id(),q.correctAnswer());
  assertTrue(game.claimFreeOpening(uid,id));assertFalse(game.claimFreeOpening(uid,id));
  assertEquals(404,assertThrows(ResponseStatusException.class,()->game.claimFreeOpening(uid(),id)).getStatusCode().value());
  var meal=game.quiz(uid,"meal:test_occurrence",false);for(var q:meal)game.answer(uid,q.attemptId(),q.id(),q.correctAnswer());
  assertThrows(ResponseStatusException.class,()->game.claimFreeOpening(uid,meal.getFirst().attemptId()));
 }
 @Test void editingAndRepublishingAUsedQuestionDoesNotRefillItsAllowance(){
  String uid=uid();var q=game.quiz(uid,"free",false).getFirst();game.answer(uid,q.attemptId(),q.id(),q.correctAnswer());
  var row=bank.findById(q.id()).orElseThrow();row.actualizar(row.getTema(),"Enunciado corregido de prueba",row.getAlternativaA(),row.getAlternativaB(),row.getAlternativaC(),row.getAlternativaD(),row.getRespuestaCorrecta(),row.getExplicacion(),row.getDificultad());bank.saveAndFlush(row);
  var ids=new ArrayList<Long>();ids.add(q.id());bank.findAll().stream().filter(p->p.getEstado()==EstadoPregunta.APROBADA&&!p.getId().equals(q.id())).limit(4).forEach(p->ids.add(p.getId()));
  var pack=store.createPackage("Compatibilidad","Prueba de versión",new BigDecimal("10.00"),"PEN",ids);var order=store.checkout(uid,new StoreModels.Checkout(pack.getId(),UUID.randomUUID()));store.reviewDemo("test-admin",order.id(),true);
  assertEquals(44,game.progress(uid).available());assertEquals(44,game.progress(uid).freeRemaining());
 }
 @Test void topicPackageRequiresExactly150ApprovedQuestionsAndRemainsPrivateUntilPurchase(){
  var course=courses.save(new Asignatura("Curso de prueba aislado"));var topic=topics.save(new Tema("Tema de prueba aislado",course));
  var a=subtopics.save(new Subtema("Subtema A",topic));var b=subtopics.save(new Subtema("Subtema B",topic));
  for(int i=0;i<149;i++)question(topic,i%2==0?a:b,i);
  assertThrows(IllegalArgumentException.class,()->store.createTopicPackage(topic.getId(),"Paquete","Prueba",new BigDecimal("12.00"),"PEN"));
  question(topic,b,149);store.createTopicPackage(topic.getId(),"Paquete","Prueba",new BigDecimal("12.00"),"PEN");
  var pack=packages.findAll().getLast();assertEquals(150,pack.getQuestionCount());assertEquals(course.getNombre(),pack.getCourse());assertEquals(topic.getNombre(),pack.getTopic());
  String owner=uid();var order=store.checkout(owner,new StoreModels.Checkout(pack.getId(),UUID.randomUUID()));
  assertEquals(45,game.progress(owner).available());store.reviewDemo("test-admin",order.id(),true);
  assertEquals(195,game.progress(owner).available());assertEquals(45,game.progress(uid()).available());
  assertThrows(ResponseStatusException.class,()->store.checkout(owner,new StoreModels.Checkout(pack.getId(),UUID.randomUUID())));
  question(topic,a,150);assertThrows(IllegalArgumentException.class,()->store.createTopicPackage(topic.getId(),"Otro","Prueba",new BigDecimal("12.00"),"PEN"));
 }
 @Test void subtopicsCannotBeAssignedToAnUnrelatedTopic(){
  var t=topics.findAll().getFirst();var other=topics.findAll().stream().filter(x->!x.getId().equals(t.getId())).findFirst().orElseThrow();
  var q=new Pregunta(t,"Prueba aislada","A","B","C","D",OpcionPregunta.A,"Explicación",NivelDificultad.FACIL,OrigenPregunta.MANUAL,EstadoPregunta.APROBADA);
  assertThrows(IllegalArgumentException.class,()->q.asignarSubtema(subtopics.findByTemaIdAndNombreIgnoreCase(other.getId(),"General").orElseThrow()));
 }
 @Test @WithMockUser(roles = "ADMIN") void newAdminPagesRenderWithProtectedForms()throws Exception{
  mvc.perform(get("/admin/contenido")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("150"))).andExpect(content().string(org.hamcrest.Matchers.containsString("_csrf")));
  mvc.perform(post("/admin/contenido/cursos").param("name","Curso bloqueado")).andExpect(status().isForbidden());
  mvc.perform(get("/admin/paquetes")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("150")));
 }
 @Test @Transactional(propagation=org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
 void concurrentDevicesShareTheSameQuizAndConsumeOnlyOnce()throws Exception{
  String uid=uid();game.progress(uid);
  try(var executor=java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()){
   var first=executor.submit(()->game.quiz(uid,"free",false));var second=executor.submit(()->game.quiz(uid,"free",false));
   assertEquals(first.get(),second.get());var q=first.get().getFirst();
   var a=executor.submit(()->game.answer(uid,q.attemptId(),q.id(),q.correctAnswer()));var b=executor.submit(()->game.answer(uid,q.attemptId(),q.id(),q.correctAnswer()));
   assertTrue(a.get().correct());assertTrue(b.get().correct());assertEquals(1,game.progress(uid).used());
   for(var question:first.get())game.answer(uid,question.attemptId(),question.id(),question.correctAnswer());
   var claimA=executor.submit(()->game.claimFreeOpening(uid,q.attemptId()));var claimB=executor.submit(()->game.claimFreeOpening(uid,q.attemptId()));
   assertNotEquals(claimA.get(),claimB.get());
  }
 }
 private void question(Tema topic,Subtema subtopic,int i){var q=new Pregunta(topic,"Pregunta sintética para pruebas " + i,"A","B","C","D",OpcionPregunta.A,"Explicación de prueba",NivelDificultad.FACIL,OrigenPregunta.MANUAL,EstadoPregunta.APROBADA);q.asignarSubtema(subtopic);bank.save(q);}
}
