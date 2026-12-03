package com.petmin.learn.market;

import com.fasterxml.jackson.databind.*;
import com.petmin.learn.entity.*;
import com.petmin.learn.repository.*;
import com.petmin.learn.store.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Explicit, versioned import. Never replaces a purchased snapshot or user-authored question. */
@Component @Order(20)
@Profile("!migrate-h2")
@ConditionalOnProperty(name="petmin.catalog.import-enabled",havingValue="true")
public class CompleteCatalogImporter implements ApplicationRunner {
 public static final String VERSION="complete-catalog-v1";
 private final AsignaturaRepository courses; private final TemaRepository topics;
 private final SubtemaRepository subtopics; private final PreguntaRepository bank;
 private final MarcaInicializacionRepository markers;private final StoreService store;
 private final StorePackageRepository packages; private final ObjectMapper mapper;private final String configuredPrice;
 public CompleteCatalogImporter(AsignaturaRepository c,TemaRepository t,SubtemaRepository s,PreguntaRepository b,MarcaInicializacionRepository m,StoreService service,StorePackageRepository p,ObjectMapper j,@Value("${petmin.catalog.demo-price:}")String price){courses=c;topics=t;subtopics=s;bank=b;markers=m;store=service;packages=p;mapper=j;configuredPrice=price;}
 public record Entry(String course,String topic,String subtopic,String prompt,List<String> options,int correctAnswer,String answer,String explanation,String skill,JsonNode evidence){}
 public static void validate(Entry q){
  if(q.course()==null||q.course().isBlank()||q.topic()==null||q.topic().isBlank()||q.subtopic()==null||q.subtopic().isBlank()||q.prompt()==null||q.prompt().isBlank()||q.prompt().length()>500||q.explanation()==null||q.explanation().isBlank()||q.explanation().length()>1000)throw new IllegalArgumentException("Contenido incompleto o demasiado largo.");
  if(q.options()==null||q.options().size()!=4||q.options().stream().anyMatch(s->s==null||s.isBlank()||s.length()>250)||q.options().stream().map(s->s.strip().toLowerCase(Locale.ROOT)).distinct().count()!=4||q.correctAnswer()<0||q.correctAnswer()>3||!q.options().get(q.correctAnswer()).equals(q.answer()))throw new IllegalArgumentException("Se requieren cuatro alternativas distintas y una única respuesta correcta.");
 }
 public List<Entry> definitions()throws Exception{
  try(var input=new ClassPathResource("catalog/complete-v1.json").getInputStream()){
   var root=mapper.readTree(input);if(!VERSION.equals(root.path("version").asText()))throw new IllegalArgumentException("Versión de contenido incorrecta.");
   var entries=new ArrayList<Entry>();for(var node:root.path("questions")){var q=mapper.treeToValue(node,Entry.class);validate(q);entries.add(q);}
   var groups=new HashMap<String,Integer>();var prompts=new HashSet<String>();
   for(var q:entries){groups.merge(q.course()+"/"+q.topic(),1,Integer::sum);if(!prompts.add(QuestionOrder.fingerprint(q.prompt())))throw new IllegalArgumentException("El catálogo contiene enunciados duplicados.");}
   if(groups.size()!=11||groups.values().stream().anyMatch(n->n!=150))throw new IllegalArgumentException("Cada uno de los once temas debe aportar 150 preguntas de origen.");
   return List.copyOf(entries);
  }
 }
 @Override @Transactional public void run(ApplicationArguments args)throws Exception{
  if(markers.existsById(VERSION))return;
  var entries=definitions();
  BigDecimal price;
  if(!configuredPrice.isBlank())price=new BigDecimal(configuredPrice);
  else price=packages.findAll().stream().filter(p->p.getCurrency().equals("PEN")&&p.getPrice().signum()>0).sorted(Comparator.comparing(StorePackage::getId)).map(StorePackage::getPrice).findFirst().orElseThrow(()->new IllegalStateException("Configura PETMIN_CATALOG_DEMO_PRICE para publicar los paquetes de prueba; no se inventó un precio."));
  if(price.signum()<=0||price.scale()>2)throw new IllegalArgumentException("Precio de referencia inválido.");
  var grouped=new LinkedHashMap<String,List<Entry>>();for(var q:entries)grouped.computeIfAbsent(q.course()+"/"+q.topic(),ignored->new ArrayList<>()).add(q);
  // Preflight before modifying the bank. Existing content above the target needs editorial selection.
  for(var list:grouped.values()){
   var d=list.getFirst();var existing=bank.findByEstadoOrderByTemaNombreAscIdAsc(EstadoPregunta.APROBADA).stream().filter(q->q.getTema().getNombre().equals(d.topic())&&q.getTema().getAsignatura().getNombre().equals(d.course())).toList();
   if(existing.size()>150||existing.stream().map(q->QuestionOrder.fingerprint(q.getEnunciado())).distinct().count()!=existing.size())throw new IllegalStateException("Revisa el tema «"+d.topic()+"»: supera 150 preguntas o contiene duplicados. No se eliminó contenido.");
  }
  var seen=new HashSet<String>();bank.findAll().forEach(q->seen.add(QuestionOrder.fingerprint(q.getEnunciado())));
  for(var list:grouped.values()){
   var d=list.getFirst();var course=courses.findByNombreIgnoreCase(d.course()).orElseGet(()->courses.save(new Asignatura(d.course())));
   var topic=topics.findAll().stream().filter(t->t.getAsignatura().getId().equals(course.getId())&&t.getNombre().equals(d.topic())).findFirst().orElseGet(()->topics.save(new Tema(d.topic(),course)));
   var categories=new LinkedHashMap<String,Subtema>();for(var item:list)categories.computeIfAbsent(item.subtopic(),name->subtopics.findByTemaIdAndNombreIgnoreCase(topic.getId(),name).orElseGet(()->subtopics.save(new Subtema(name,topic))));
   var original=bank.findByEstadoOrderByTemaNombreAscIdAsc(EstadoPregunta.APROBADA).stream().filter(q->q.getTema().getId().equals(topic.getId())).toList();
   for(var q:original)if(q.getSubtema()==null||q.getSubtema().getNombre().equals("General"))q.asignarSubtema(categories.values().iterator().next());
   int count=original.size();
   for(var item:list){
    if(count==150)break;
    if(!seen.add(QuestionOrder.fingerprint(item.prompt())))continue;
    var q=new Pregunta(topic,item.prompt(),item.options().get(0),item.options().get(1),item.options().get(2),item.options().get(3),OpcionPregunta.values()[item.correctAnswer()],item.explanation(),item.skill().startsWith("reading")||item.skill().equals("family-relations")?NivelDificultad.INTERMEDIO:NivelDificultad.FACIL,OrigenPregunta.MANUAL,EstadoPregunta.APROBADA);
    q.asignarSubtema(categories.get(item.subtopic()));bank.save(q);count++;
   }
   if(count!=150)throw new IllegalStateException("No se pudo completar el tema «"+d.topic()+"» con contenido distinto.");
   boolean published=packages.findAll().stream().anyMatch(p->d.course().equals(p.getCourse())&&d.topic().equals(p.getTopic())&&p.getQuestionCount()==150);
   if(!published)store.createTopicPackage(topic.getId(),d.topic(),"150 preguntas de "+d.topic()+", organizadas en subtemas, con cuatro alternativas y explicación. Paquete de prueba.",price,"PEN");
  }
  markers.save(new MarcaInicializacion(VERSION,Instant.now()));
 }
}
