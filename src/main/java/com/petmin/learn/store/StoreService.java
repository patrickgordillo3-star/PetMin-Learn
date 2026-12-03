package com.petmin.learn.store;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petmin.learn.entity.*;
import com.petmin.learn.repository.PreguntaRepository;
import java.math.*;
import java.security.SecureRandom;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
@Service @Transactional(readOnly=true)
public class StoreService {
 private final StorePackageRepository packages; private final PurchaseOrderRepository orders; private final PreguntaRepository questions;
 private final ObjectMapper json; private final boolean demo;
 public StoreService(StorePackageRepository p,PurchaseOrderRepository o,PreguntaRepository q,ObjectMapper j,@Value("${petmin.store.demo-enabled:false}") boolean demo){packages=p;orders=o;questions=q;json=j;this.demo=demo;}
 public boolean demoEnabled(){return demo;}
 public record PackDetail(StoreModels.Pack pack,Map<String,Long> subtopics){}
 public PackDetail publicDetail(Long id){
  var p=packages.findById(id).filter(value->value.getQuestionCount()==150&&value.getCourse()!=null&&value.getTopic()!=null).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Tema no encontrado."));
  try{var values=json.readValue(p.getQuestionsJson(),new com.fasterxml.jackson.core.type.TypeReference<List<StoreModels.Question>>(){});var counts=new TreeMap<String,Long>();for(var q:values)counts.merge(q.subtopic()==null?"General":q.subtopic(),1L,Long::sum);return new PackDetail(StoreModels.pack(p),counts);}catch(com.fasterxml.jackson.core.JsonProcessingException e){throw new IllegalStateException("No se pudo leer el tema.",e);}
 }
 public List<StoreModels.Pack> publicCatalog(){return catalog().stream().filter(p->p.questionCount()==150&&p.course()!=null&&p.topic()!=null).toList();}
 @Transactional public StoreModels.Order checkoutPublished(String uid,StoreModels.Checkout request){
  var pack=packages.findById(request.packageId()).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Paquete no encontrado."));
  if(pack.getQuestionCount()!=150||pack.getCourse()==null||pack.getTopic()==null)throw new ResponseStatusException(CONFLICT,"Este paquete pertenece al historial y no admite nuevas compras. Elige un tema de 150 preguntas.");
  return checkout(uid,request);
 }
 public List<StoreModels.Pack> catalog(){return packages.findAll().stream().map(StoreModels::pack).toList();}
 @Transactional public StorePackage createPackage(String name,String description,BigDecimal price,String currency,List<Long> ids){
  if(name==null||name.isBlank()||name.trim().length()>120||description==null||description.length()>1000)throw new IllegalArgumentException("Completa el nombre y una descripción de hasta 1000 caracteres.");
  if(price==null||price.signum()<=0||price.precision()>12||price.scale()>2||price.compareTo(new BigDecimal("9999999999.99"))>0||currency==null||!Set.of("PEN","USD").contains(currency))throw new IllegalArgumentException("Escribe un precio positivo, con hasta dos decimales, y elige la moneda.");
  if(ids==null||ids.size()<5||ids.size()>200||new HashSet<>(ids).size()!=ids.size())throw new IllegalArgumentException("Selecciona entre 5 y 200 preguntas distintas.");
  var selected=questions.findByIdIn(ids);
  if(selected.size()!=ids.size()||selected.stream().anyMatch(q->q.getEstado()!=EstadoPregunta.APROBADA))throw new IllegalArgumentException("Todas las preguntas deben existir y estar aprobadas.");
  var snapshot=selected.stream().sorted(Comparator.comparing(Pregunta::getId)).map(q->new StoreModels.Question(q.getId(),q.getTema().getNombre(),q.getEnunciado(),List.of(q.getAlternativaA(),q.getAlternativaB(),q.getAlternativaC(),q.getAlternativaD()),q.getRespuestaCorrecta().ordinal(),q.getExplicacion(),q.getTema().getAsignatura().getNombre(),q.getSubtema()==null?"General":q.getSubtema().getNombre())).toList();
  try {return packages.save(new StorePackage(name.trim(),description.trim(),price,currency,json.writeValueAsString(snapshot),snapshot.size()));}
  catch(com.fasterxml.jackson.core.JsonProcessingException e){throw new IllegalStateException("No se pudo preparar el paquete.",e);}
 }
 @Transactional public void createTopicPackage(Long topicId,String name,String description,BigDecimal price,String currency){
  var selected=questions.findByEstadoOrderByTemaNombreAscIdAsc(EstadoPregunta.APROBADA).stream().filter(q->q.getTema().getId().equals(topicId)).toList();
  if(selected.size()!=150)throw new IllegalArgumentException("El tema necesita exactamente 150 preguntas aprobadas antes de publicar su paquete.");
  if(selected.stream().anyMatch(q->q.getSubtema()==null||!q.getSubtema().getTema().getId().equals(topicId)))throw new IllegalArgumentException("Organiza todas las preguntas en subtemas del tema seleccionado.");
  var pack=createPackage(name,description,price,currency,selected.stream().map(Pregunta::getId).toList());
  pack.tagTopic(selected.getFirst().getTema().getAsignatura().getNombre(),selected.getFirst().getTema().getNombre());
 }
 private void requireDemo(){if(!demo)throw new ResponseStatusException(SERVICE_UNAVAILABLE,"El checkout de prueba está deshabilitado. No hay una pasarela de cobro real configurada.");}
 @Transactional public StoreModels.Order checkout(String uid,StoreModels.Checkout request){
  requireDemo();
  var pack=packages.lockById(request.packageId()).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Paquete no encontrado."));
  var existing=orders.findByFirebaseUidAndRequestId(uid,request.requestId().toString());
  if(existing.isPresent()){
   if(!"DEMO".equals(existing.get().getMode())||!existing.get().getPack().getId().equals(request.packageId()))throw new ResponseStatusException(CONFLICT,"El identificador ya corresponde a otra compra.");
   return StoreModels.order(existing.get());
  }
  if(approvedPackages(uid).stream().anyMatch(p->p.getId().equals(pack.getId())))throw new ResponseStatusException(CONFLICT,"Este paquete ya está habilitado para tu cuenta.");
  return StoreModels.order(orders.findFirstByFirebaseUidAndPackIdAndModeAndStatusOrderByCreatedAtDesc(uid,pack.getId(),"DEMO","PENDING")
   .orElseGet(()->orders.save(new PurchaseOrder(UUID.randomUUID().toString(),uid,request.requestId().toString(),pack))));
 }
 @Transactional public StoreModels.Order reviewDemo(String reviewer,String id,boolean approved){
  requireDemo();
  Long packId=orders.findDemoPackageId(id).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Orden de simulación no encontrada."));
  packages.lockById(packId).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Paquete no encontrado."));
  var order=orders.lockDemoOrder(id).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Orden de simulación no encontrada."));
  if(approved&&"PENDING".equals(order.getStatus())&&orders.existsByFirebaseUidAndPackIdAndStatusAndIdNot(order.getFirebaseUid(),packId,"APPROVED",id))
   throw new ResponseStatusException(CONFLICT,"El cliente ya tiene este paquete habilitado.");
  order.reviewDemo(reviewer,approved);
  return StoreModels.order(order);
 }
 public List<StoreModels.Order> demoOrders(String uid){
  return orders.findByFirebaseUidAndModeOrderByCreatedAtDesc(uid,"DEMO",PageRequest.of(0,50)).stream()
    .map(StoreModels::order).toList();
 }
 public List<StoreModels.Pack> owned(String uid){
  return approvedPackages(uid).stream().map(StoreModels::pack).toList();
 }
 public List<StorePackage> approvedPackages(String uid){
  var modes=demo?List.of("DEMO",MercadoPagoCheckout.MODE):List.of(MercadoPagoCheckout.MODE);
  return orders.findByFirebaseUidAndStatusAndModeInOrderByCreatedAtDesc(uid,"APPROVED",modes).stream()
   .map(PurchaseOrder::getPack).distinct().toList();
 }
 public List<StoreModels.Question> quiz(String uid){
  var unique=new LinkedHashMap<Long,StoreModels.Question>();
  for(var pack:approvedPackages(uid)){
   try {for(var q:json.readValue(pack.getQuestionsJson(),new TypeReference<List<StoreModels.Question>>(){}))unique.putIfAbsent(q.id(),q);}
   catch(com.fasterxml.jackson.core.JsonProcessingException e){throw new IllegalStateException("No se pudo leer el paquete.",e);}
  }
  var byPrompt=new LinkedHashMap<String,StoreModels.Question>();
  for(var q:unique.values())byPrompt.putIfAbsent(q.prompt().strip().toLowerCase(Locale.ROOT),q);
  var available=new ArrayList<>(byPrompt.values());
  if(available.size()<5)throw new ResponseStatusException(FORBIDDEN,"Necesitas un paquete de prueba aprobado con al menos cinco preguntas. Inicia sesión con la misma cuenta en la tienda de PetMin Learn.");
  Collections.shuffle(available,new SecureRandom());
  return List.copyOf(available.subList(0,5));
 }
}
