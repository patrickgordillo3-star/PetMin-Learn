package com.petmin.learn.market;
import com.petmin.learn.entity.*;
import com.petmin.learn.repository.*;
import java.time.Instant;
import java.util.*;
import org.springframework.boot.*;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
@Component @Order(10)
@Profile("!migrate-h2")
public class MarketplaceBootstrap implements ApplicationRunner {
 private final AsignaturaRepository courses;private final TemaRepository topics;private final SubtemaRepository subtopics;private final PreguntaRepository questions;private final MarcaInicializacionRepository markers;
 public MarketplaceBootstrap(AsignaturaRepository c,TemaRepository t,SubtemaRepository s,PreguntaRepository q,MarcaInicializacionRepository m){courses=c;topics=t;subtopics=s;questions=q;markers=m;}
 @Override @Transactional public void run(ApplicationArguments args){
  for(String name:List.of("Razonamiento Matemático (RM)","Razonamiento Verbal (RV)"))if(courses.findByNombreIgnoreCase(name).isEmpty())courses.save(new Asignatura(name));
  if(!markers.existsById("marketplace-trial-45-v1")){
   var english=courses.findByNombreIgnoreCase("Inglés Básico").orElseGet(()->courses.save(new Asignatura("Inglés Básico")));
   var topic=topics.findAll().stream().filter(t->t.getAsignatura().getId().equals(english.getId())&&t.getNombre().equals("Verbo to be")).findFirst().orElseGet(()->topics.save(new Tema("Verbo to be",english)));
   String[][] seed={
    {"Completa: «I ___ happy.»","am","is","are","be","Con «I» se usa «am»: I am happy."},
    {"Completa: «She ___ a student.»","is","am","are","be","Con «she» se usa «is»: She is a student."},
    {"Completa: «They ___ friends.»","are","am","is","be","Con «they» se usa «are»: They are friends."},
    {"Elige la forma corta de «I am».","I'm","He's","They're","She's","«I'm» es la contracción de «I am»."},
    {"Completa la pregunta: «___ you ready?»","Are","Am","Is","Be","Para preguntar con «you», se usa «Are you…?»."}
   };
   for(int i=0;i<seed.length;i++){var q=seed[i];var options=new ArrayList<>(List.of(q[1],q[2],q[3],q[4]));Collections.rotate(options,i%4);if(questions.findAllByEnunciado(q[0]).isEmpty())questions.save(new Pregunta(topic,q[0],options.get(0),options.get(1),options.get(2),options.get(3),OpcionPregunta.values()[i%4],q[5],NivelDificultad.FACIL,OrigenPregunta.MANUAL,EstadoPregunta.APROBADA));}
   markers.save(new MarcaInicializacion("marketplace-trial-45-v1",Instant.now()));
  }
  for(var t:topics.findAll())if(subtopics.findByTemaIdAndNombreIgnoreCase(t.getId(),"General").isEmpty())subtopics.save(new Subtema("General",t));
  for(var q:questions.findAll())if(q.getSubtema()==null)q.asignarSubtema(subtopics.findByTemaIdAndNombreIgnoreCase(q.getTema().getId(),"General").orElseThrow());
 }
}
