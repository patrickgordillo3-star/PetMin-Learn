package com.petmin.learn.market;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petmin.learn.entity.*;
import com.petmin.learn.repository.PreguntaRepository;
import com.petmin.learn.store.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service @Transactional
public class MobileGameService {
 private final MobileLearnerRepository learners; private final MobileQuizRepository quizzes;
 private final UsedQuestionRepository used; private final PreguntaRepository bank;
 private final PurchaseOrderRepository orders; private final ObjectMapper json; private final boolean demo;
 public MobileGameService(MobileLearnerRepository l,MobileQuizRepository q,UsedQuestionRepository u,PreguntaRepository b,PurchaseOrderRepository o,ObjectMapper j,@Value("${petmin.store.demo-enabled:false}")boolean demo){learners=l;quizzes=q;used=u;bank=b;orders=o;json=j;this.demo=demo;}
 public record PlayQuestion(long id,String topic,String prompt,List<String> options,int correctAnswer,String explanation,String course,String subtopic,String attemptId,boolean answeredCorrectly){}
 public record AnswerResult(boolean correct,String status){}
 public record Progress(int freeTotal,long freeRemaining,int available,int used,List<History> history){}
 public record History(long questionId,String topic,String prompt,String status,boolean correct,Instant usedAt){}
 private MobileLearner learner(String uid){
  var found=learners.lock(uid);if(found.isPresent())return found.get();
  var first=new LinkedHashMap<String,StoreModels.Question>();
  bank.findByEstadoOrderByTemaNombreAscIdAsc(EstadoPregunta.APROBADA).stream().sorted(Comparator.comparing(Pregunta::getId)).forEach(q->{
   var snapshot=snapshot(q);first.putIfAbsent(QuestionOrder.fingerprint(snapshot.prompt()),snapshot);
  });
  if(first.size()<45)throw new ResponseStatusException(SERVICE_UNAVAILABLE,"El banco gratuito todavía no tiene 45 preguntas aprobadas distintas. El administrador debe completar su publicación.");
  return learners.saveAndFlush(new MobileLearner(uid,write(first.values().stream().limit(45).toList())));
 }
 public static StoreModels.Question snapshot(Pregunta q){return new StoreModels.Question(q.getId(),q.getTema().getNombre(),q.getEnunciado(),List.of(q.getAlternativaA(),q.getAlternativaB(),q.getAlternativaC(),q.getAlternativaD()),q.getRespuestaCorrecta().ordinal(),q.getExplicacion(),q.getTema().getAsignatura().getNombre(),q.getSubtema()==null?"General":q.getSubtema().getNombre());}
 private String write(Object value){try{return json.writeValueAsString(value);}catch(Exception e){throw new IllegalStateException("No se pudo guardar el cuestionario.",e);}}
 private List<StoreModels.Question> read(String value){try{return json.readValue(value,new TypeReference<List<StoreModels.Question>>(){});}catch(Exception e){throw new IllegalStateException("No se pudo leer el contenido publicado.",e);}}
 private List<StoreModels.Question> pool(MobileLearner l){
  var result=new LinkedHashMap<Long,StoreModels.Question>();
  if(demo)for(var order:orders.findByFirebaseUidAndStatusAndModeOrderByCreatedAtDesc(l.uid,"APPROVED","DEMO"))for(var q:read(order.getPack().getQuestionsJson()))result.putIfAbsent(q.id(),q);
  for(var q:read(l.trialJson))result.putIfAbsent(q.id(),q);
  var prompts=new LinkedHashMap<String,StoreModels.Question>();for(var q:result.values())prompts.putIfAbsent(QuestionOrder.fingerprint(q.prompt()),q);
  return List.copyOf(prompts.values());
 }
 public List<PlayQuestion> quiz(String uid,String scope,boolean fresh){
  if(scope==null||!scope.matches("free|meal:[A-Za-z0-9:_-]{1,150}"))throw new ResponseStatusException(BAD_REQUEST,"Identificador de reto inválido.");
  var l=learner(uid);var active=quizzes.findByUidAndClosedFalseOrderByCreatedAtAsc(uid);
  for(var attempt:active)if(attempt.scope.equals(scope)){
   if(!fresh)return play(attempt);
   attempt.closed=true;
  }
  var excluded=new HashSet<String>();var usedIds=new HashSet<Long>();for(var row:used.findByUidOrderByUsedAtDesc(uid)){excluded.add(row.fingerprint);usedIds.add(row.questionId);}
  // Reserve questions in other recent challenges without consuming them on download.
  for(var attempt:active)if(!attempt.closed&&attempt.createdAt.isAfter(Instant.now().minus(Duration.ofHours(24))))for(var q:read(attempt.questionsJson))excluded.add(QuestionOrder.fingerprint(q.prompt()));
  var available=new ArrayList<>(pool(l).stream().filter(q->!usedIds.contains(q.id())&&!excluded.contains(QuestionOrder.fingerprint(q.prompt()))).toList());
  if(available.size()<5)throw new ResponseStatusException(CONFLICT,"No quedan cinco preguntas nuevas disponibles. Termina tus retos pendientes o explora los paquetes de la tienda. Las comidas programadas conservan su respaldo en el ESP32.");
  var groups=new ArrayList<>(available.stream().collect(java.util.stream.Collectors.groupingBy(q->q.course()==null?"Contenido anterior":q.course())).values().stream().filter(g->g.size()>=5).toList());
  if(groups.isEmpty())throw new ResponseStatusException(CONFLICT,"No quedan cinco preguntas nuevas del mismo curso. Consulta tus paquetes y los retos pendientes.");
  Collections.shuffle(groups,new java.security.SecureRandom());available=new ArrayList<>(groups.getFirst());
  Collections.shuffle(available,new java.security.SecureRandom());
  var selected=QuestionOrder.shuffle(available.subList(0,5),l.lastPosition);
  l.lastPosition=selected.getLast().correctAnswer();
  var attempt=quizzes.save(new MobileQuiz(UUID.randomUUID().toString(),uid,scope,write(selected)));
  return play(attempt);
 }
 private List<PlayQuestion> play(MobileQuiz attempt){
  var questions=read(attempt.questionsJson);var result=new ArrayList<PlayQuestion>();
  for(int i=0;i<questions.size();i++){var q=questions.get(i);result.add(new PlayQuestion(q.id(),q.topic(),q.prompt(),q.options(),q.correctAnswer(),q.explanation(),q.course(),q.subtopic(),attempt.id,(attempt.correctMask&(1<<i))!=0));}
  return List.copyOf(result);
 }
 public AnswerResult answer(String uid,String attemptId,long questionId,int selected){
  var learner=learner(uid);if(selected<0||selected>3)throw new ResponseStatusException(BAD_REQUEST,"Selecciona una de las cuatro alternativas.");
  var attempt=quizzes.findByIdAndUid(attemptId,uid).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Reto no encontrado para esta cuenta."));
  var values=read(attempt.questionsJson);int index=-1;for(int i=0;i<values.size();i++)if(values.get(i).id()==questionId){index=i;break;}
  if(index<0)throw new ResponseStatusException(BAD_REQUEST,"La pregunta no pertenece a este reto.");
  if(attempt.closed && attempt.correctMask!=31)throw new ResponseStatusException(CONFLICT,"Este reto fue reemplazado. Abre el reto actual antes de responder.");
  var q=values.get(index);boolean correct=selected==q.correctAnswer();String fingerprint=QuestionOrder.fingerprint(q.prompt());
  var existing=used.findByUidAndFingerprint(uid,fingerprint);
  if(used.findByUidAndQuestionId(uid,q.id()).filter(r->!r.quizId.equals(attempt.id)).isPresent())throw new ResponseStatusException(CONFLICT,"Esta pregunta ya fue usada en otro reto.");
  if(existing.isPresent()){
   if(!existing.get().quizId.equals(attempt.id))throw new ResponseStatusException(CONFLICT,"Esta pregunta ya fue usada en otro reto.");
   existing.get().correct|=correct;
  }else used.save(new UsedQuestion(uid,fingerprint,attempt.id,q.id(),q.prompt(),q.topic(),correct));
  if(correct)attempt.correctMask|=1<<index;
  if(attempt.correctMask==31)attempt.closed=true;
  learner.lastPosition=q.correctAnswer();
  return new AnswerResult(correct,"USADA");
 }
 public record LibraryPack(StoreModels.Pack pack,int remaining,int used){}
 public List<LibraryPack> library(String uid){
  learner(uid);var history=used.findByUidOrderByUsedAtDesc(uid);var ids=new HashSet<Long>();var fingerprints=new HashSet<String>();history.forEach(r->{ids.add(r.questionId);fingerprints.add(r.fingerprint);});
  if(!demo)return List.of();
  return orders.findByFirebaseUidAndStatusAndModeOrderByCreatedAtDesc(uid,"APPROVED","DEMO").stream().map(PurchaseOrder::getPack).distinct().map(p->{var values=read(p.getQuestionsJson());int remaining=(int)values.stream().filter(q->!ids.contains(q.id())&&!fingerprints.contains(QuestionOrder.fingerprint(q.prompt()))).count();return new LibraryPack(StoreModels.pack(p),remaining,values.size()-remaining);}).toList();
 }
 public Progress progress(String uid){
  var l=learner(uid);var rows=used.findByUidOrderByUsedAtDesc(uid);var fingerprints=new HashSet<String>();var ids=new HashSet<Long>();rows.forEach(r->{fingerprints.add(r.fingerprint);ids.add(r.questionId);});
  return new Progress(45,read(l.trialJson).stream().filter(q->!ids.contains(q.id())&&!fingerprints.contains(QuestionOrder.fingerprint(q.prompt()))).count(),(int)pool(l).stream().filter(q->!ids.contains(q.id())&&!fingerprints.contains(QuestionOrder.fingerprint(q.prompt()))).count(),rows.size(),rows.stream().limit(100).map(r->new History(r.questionId,r.topic,r.prompt,"Usada",r.correct,r.usedAt)).toList());
 }
 public boolean claimFreeOpening(String uid,String attemptId){
  learner(uid);
  var attempt=quizzes.findByIdAndUid(attemptId,uid).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Reto no encontrado para esta cuenta."));
  if(!attempt.scope.equals("free")||attempt.correctMask!=31)throw new ResponseStatusException(FORBIDDEN,"Completa las cinco respuestas del reto libre antes de solicitar su apertura.");
  if(attempt.rewardClaimed)return false;
  attempt.rewardClaimed=true;
  return true;
 }
}
