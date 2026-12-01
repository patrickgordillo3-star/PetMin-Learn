package com.petmin.learn.market;
import com.petmin.learn.entity.*;
import com.petmin.learn.repository.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service @Transactional
public class ContentService {
 private final AsignaturaRepository courses;private final TemaRepository topics;private final SubtemaRepository subtopics;private final PreguntaRepository questions;
 public ContentService(AsignaturaRepository a,TemaRepository t,SubtemaRepository s,PreguntaRepository q){courses=a;topics=t;subtopics=s;questions=q;}
 public record TopicView(Long id,String course,String name,long approved,List<String> subtopics){public boolean ready(){return approved==150;}}
 public List<Asignatura> courses(){return courses.findAll();}
 public List<TopicView> topics(){var all=questions.findAll();var sub=subtopics.findAllByOrderByNombreAsc();return topics.findAllByOrderByNombreAsc().stream().map(t->new TopicView(t.getId(),t.getAsignatura().getNombre(),t.getNombre(),all.stream().filter(q->q.getTema().getId().equals(t.getId())&&q.getEstado()==EstadoPregunta.APROBADA).count(),sub.stream().filter(s->s.getTema().getId().equals(t.getId())).map(Subtema::getNombre).toList())).toList();}
 private String name(String name){if(name==null||name.isBlank()||name.strip().length()>120)throw new IllegalArgumentException("Escribe un nombre de entre 1 y 120 caracteres.");return name.strip();}
 public void createCourse(String raw){String name=name(raw);if(courses.findByNombreIgnoreCase(name).isPresent())throw new IllegalArgumentException("Ese curso ya existe.");courses.save(new Asignatura(name));}
 public void createTopic(Long courseId,String raw){String name=name(raw);var course=courses.findById(courseId).orElseThrow(()->new IllegalArgumentException("Selecciona un curso existente."));if(topics.findAll().stream().anyMatch(t->t.getAsignatura().getId().equals(courseId)&&t.getNombre().equalsIgnoreCase(name)))throw new IllegalArgumentException("Ese tema ya existe en el curso.");var topic=topics.save(new Tema(name,course));subtopics.save(new Subtema("General",topic));}
 public void createSubtopic(Long topicId,String raw){String name=name(raw);var topic=topics.findById(topicId).orElseThrow(()->new IllegalArgumentException("Selecciona un tema existente."));if(subtopics.findByTemaIdAndNombreIgnoreCase(topicId,name).isPresent())throw new IllegalArgumentException("Ese subtema ya existe.");subtopics.save(new Subtema(name,topic));}
}
